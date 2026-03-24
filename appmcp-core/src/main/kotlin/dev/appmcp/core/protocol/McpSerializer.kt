package dev.appmcp.core.protocol

import kotlinx.serialization.json.Json

/**
 * Shared Json instance for the entire SDK.
 * lenient = true because MCP spec allows extra fields for forward-compatibility.
 */
val McpJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = false
    prettyPrint = false
    coerceInputValues = true
}
