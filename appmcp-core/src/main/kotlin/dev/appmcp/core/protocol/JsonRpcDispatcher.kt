package dev.appmcp.core.protocol

import dev.appmcp.core.McpToolRegistry
import dev.appmcp.core.McpResourceRegistry
import dev.appmcp.core.McpPromptRegistry
import dev.appmcp.core.McpSession
import kotlinx.serialization.json.*
import timber.log.Timber

/**
 * Routes incoming JSON-RPC requests to the correct registry handler.
 */
class JsonRpcDispatcher(
    private val session: McpSession,
    private val toolRegistry: McpToolRegistry,
    private val resourceRegistry: McpResourceRegistry,
    private val promptRegistry: McpPromptRegistry,
) {
    suspend fun dispatch(request: McpMessage.Request): McpMessage.Response {
        Timber.d("MCP dispatch: ${request.method} id=${request.id}")
        return try {
            val result = when (request.method) {
                "initialize"              -> handleInitialize(request)
                "tools/list"             -> toolRegistry.list()
                "tools/call"             -> toolRegistry.call(session, request.params)
                "resources/list"         -> resourceRegistry.list()
                "resources/read"         -> resourceRegistry.read(session, request.params)
                "resources/subscribe"    -> resourceRegistry.subscribe(session, request.params)
                "prompts/list"           -> promptRegistry.list()
                "prompts/get"            -> promptRegistry.get(session, request.params)
                "ping"                   -> buildJsonObject { put("pong", true) }
                else -> throw McpException(
                    McpRpcError.METHOD_NOT_FOUND,
                    "Unknown method: ${request.method}"
                )
            }
            McpMessage.Response(id = request.id, result = result)
        } catch (e: McpException) {
            Timber.w(e, "MCP handled error for ${request.method}")
            McpMessage.Response(
                id = request.id,
                error = McpRpcError(e.code, e.message ?: "Unknown error")
            )
        } catch (e: Exception) {
            Timber.e(e, "MCP internal error for ${request.method}")
            McpMessage.Response(
                id = request.id,
                error = McpRpcError(McpRpcError.INTERNAL_ERROR, e.message ?: "Internal error")
            )
        }
    }

    private fun handleInitialize(request: McpMessage.Request): JsonElement {
        val clientInfo = request.params
        Timber.i("MCP session initialized: $clientInfo")
        session.markInitialized(clientInfo)
        return buildJsonObject {
            put("protocolVersion", "2024-11-05")
            putJsonObject("serverInfo") {
                put("name", "AppMCP")
                put("version", "0.1.0")
            }
            putJsonObject("capabilities") {
                putJsonObject("tools") { put("listChanged", true) }
                putJsonObject("resources") {
                    put("subscribe", true)
                    put("listChanged", true)
                }
                putJsonObject("prompts") { put("listChanged", true) }
                put("logging", JsonObject(emptyMap()))
            }
        }
    }
}

class McpException(val code: Int, message: String) : Exception(message)
