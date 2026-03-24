package dev.appmcp.core.model

import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Runtime representation of a registered MCP tool.
 * Instances are created by the KSP processor or the DSL builder.
 */
data class McpToolDefinition(
    val name: String,
    val description: String,
    val inputSchema: JsonObject,           // JSON Schema for parameters
    val permission: McpPermission,
    val sensitivity: Sensitivity,
    val requiresExplicitConfirmation: Boolean,
    val handler: suspend (args: JsonElement, session: dev.appmcp.core.McpSession) -> JsonElement
)
