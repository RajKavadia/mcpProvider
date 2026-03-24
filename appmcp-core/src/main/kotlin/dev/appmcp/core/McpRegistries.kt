package dev.appmcp.core

import dev.appmcp.core.model.McpToolDefinition
import dev.appmcp.core.model.McpResourceDefinition
import dev.appmcp.core.protocol.McpException
import dev.appmcp.core.protocol.McpRpcError
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.serialization.json.*

class McpToolRegistry {
    private val tools = mutableMapOf<String, McpToolDefinition>()

    fun register(tool: McpToolDefinition) {
        require(tool.name.isNotBlank()) { "Tool name cannot be blank" }
        tools[tool.name] = tool
    }

    fun list(): JsonElement = buildJsonObject {
        putJsonArray("tools") {
            tools.values.forEach { tool ->
                addJsonObject {
                    put("name", tool.name)
                    put("description", tool.description)
                    put("inputSchema", tool.inputSchema)
                }
            }
        }
    }

    suspend fun call(session: McpSession, params: JsonElement?): JsonElement {
        val obj = params as? JsonObject
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "params must be an object")
        val name = obj["name"]?.jsonPrimitive?.content
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "Missing tool name")
        val tool = tools[name]
            ?: throw McpException(McpRpcError.TOOL_NOT_FOUND, "Tool not found: $name")

        session.requirePermission(tool.permission, tool.sensitivity, tool.requiresExplicitConfirmation)

        val args = obj["arguments"] ?: JsonObject(emptyMap())
        val result = tool.handler(args, session)

        session.auditLog.record(toolName = name, args = args, granted = true, sessionId = session.id)

        return buildJsonObject {
            putJsonArray("content") {
                addJsonObject {
                    put("type", "text")
                    put("text", result.toString())
                }
            }
            put("isError", false)
        }
    }

    suspend fun callDirect(name: String, args: JsonElement): JsonElement {
        val tool = tools[name] ?: throw McpException(McpRpcError.TOOL_NOT_FOUND, "Tool not found: $name")
        // Direct calls (from IPC) bypass the standard session.requirePermission check
        // because the IPC bridge handles its own security.
        return tool.handler(args, McpSession.systemSession())
    }
}

class McpResourceRegistry {
    private val resources = mutableMapOf<String, McpResourceDefinition>()
    val changes = MutableSharedFlow<String>(extraBufferCapacity = 64)

    fun register(resource: McpResourceDefinition) {
        resources[resource.uri] = resource
    }

    fun list(): JsonElement = buildJsonObject {
        putJsonArray("resources") {
            resources.values.forEach { res ->
                addJsonObject {
                    put("uri", res.uri)
                    put("name", res.name)
                    put("description", res.description)
                    put("mimeType", res.mimeType)
                }
            }
        }
    }

    suspend fun read(session: McpSession, params: JsonElement?): JsonElement {
        val obj = params as? JsonObject
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "params must be an object")
        val uri = obj["uri"]?.jsonPrimitive?.content
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "Missing uri")
        val resource = resources[uri]
            ?: throw McpException(McpRpcError.RESOURCE_NOT_FOUND, "Resource not found: $uri")

        session.requirePermission(resource.permission)

        val content = resource.reader(uri, session)
        return buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    put("uri", uri)
                    put("mimeType", resource.mimeType)
                    put("text", content.toString())
                }
            }
        }
    }

    suspend fun subscribe(session: McpSession, params: JsonElement?): JsonElement {
        val uri = (params as? JsonObject)?.get("uri")?.jsonPrimitive?.content
            ?: throw McpException(McpRpcError.INVALID_PARAMS, "Missing uri")
        session.addSubscription(uri)
        return JsonObject(emptyMap())
    }

    suspend fun notifyChange(uri: String) {
        changes.emit(uri)
    }
}

class McpPromptRegistry {
    fun list(): JsonElement = buildJsonObject { putJsonArray("prompts") { } }
    suspend fun get(session: McpSession, params: JsonElement?): JsonElement = throw McpException(McpRpcError.METHOD_NOT_FOUND, "Prompts not implemented yet")
}
