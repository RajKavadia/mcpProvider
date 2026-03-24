package dev.appmcp.core

import dev.appmcp.core.protocol.JsonRpcDispatcher
import dev.appmcp.core.protocol.McpJson
import dev.appmcp.core.protocol.McpMessage
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpPermissionEngine
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.server.websocket.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.http.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonObject
import timber.log.Timber

/**
 * Top-level MCP server. Hosts HTTP/SSE and WebSocket transports simultaneously.
 */
class McpServer(
    private val port: Int = 8765,
    private val toolRegistry: McpToolRegistry,
    private val resourceRegistry: McpResourceRegistry,
    private val promptRegistry: McpPromptRegistry,
    private val sessionManager: McpSessionManager,
    private val permissionEngine: McpPermissionEngine,
    private val auditLog: McpAuditLog,
) {
    private var engine: EmbeddedServer<*, *>? = null

    fun start() {
        engine = embeddedServer(CIO, port = port) {
            install(SSE)
            install(WebSockets)

            routing {
                sse("/mcp/sse") {
                    val session = sessionManager.createSession()
                    try {
                        launch {
                            resourceRegistry.changes.collectLatest { uri ->
                                if (session.isSubscribed(uri)) {
                                    val notification = McpMessage.Notification(
                                        method = "notifications/resources/updated",
                                        params = McpJson.parseToJsonElement("""{"uri":"$uri"}""")
                                    )
                                    send(McpJson.encodeToString(McpMessage.serializer(), notification))
                                }
                            }
                        }
                        // Keep connection alive
                        while (true) { kotlinx.coroutines.delay(1000) }
                    } finally {
                        sessionManager.closeSession(session.id)
                    }
                }

                post("/mcp/message") {
                    val sessionId = call.request.queryParameters["sessionId"]
                        ?: return@post call.respond(HttpStatusCode.BadRequest, "Missing sessionId")
                    val session = sessionManager.getSession(sessionId)
                        ?: return@post call.respond(HttpStatusCode.Gone, "Session expired")

                    val body = call.receiveText()
                    val request = McpJson.decodeFromString<McpMessage.Request>(body)
                    val dispatcher = JsonRpcDispatcher(session, toolRegistry, resourceRegistry, promptRegistry)
                    val response = dispatcher.dispatch(request)
                    call.respondText(McpJson.encodeToString(McpMessage.serializer(), response), ContentType.Application.Json)
                }

                webSocket("/mcp/ws") {
                    val session = sessionManager.createSession()
                    val dispatcher = JsonRpcDispatcher(session, toolRegistry, resourceRegistry, promptRegistry)
                    try {
                        for (frame in incoming) {
                            val text = (frame as? io.ktor.websocket.Frame.Text)?.readText() ?: continue
                            val request = runCatching { McpJson.decodeFromString<McpMessage.Request>(text) }.getOrElse {
                                Timber.w("Unparseable WS message: $text")
                                continue
                            }
                            val response = dispatcher.dispatch(request)
                            outgoing.send(io.ktor.websocket.Frame.Text(McpJson.encodeToString(McpMessage.serializer(), response)))
                        }
                    } finally {
                        sessionManager.closeSession(session.id)
                    }
                }
            }
        }
        engine!!.start(wait = false)
        Timber.i("McpServer started on port $port")
    }

    fun stop() {
        sessionManager.closeAll()
        engine?.stop(1_000, 5_000)
        engine = null
        Timber.i("McpServer stopped")
    }
}
