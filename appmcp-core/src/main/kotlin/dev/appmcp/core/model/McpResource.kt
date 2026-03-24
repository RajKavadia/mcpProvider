package dev.appmcp.core.model

import dev.appmcp.annotations.McpPermission
import kotlinx.serialization.json.JsonElement

data class McpResourceDefinition(
    val uri: String,               // e.g. "orders://recent" or "user://profile"
    val name: String,
    val description: String,
    val mimeType: String,          // e.g. "application/json", "text/plain"
    val permission: McpPermission,
    val reader: suspend (uri: String, session: dev.appmcp.core.McpSession) -> JsonElement
)
