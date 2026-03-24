package dev.appmcp.core.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// JSON-RPC 2.0 message types as a sealed hierarchy.
@Serializable
sealed class McpMessage {

    @Serializable
    @SerialName("request")
    data class Request(
        val jsonrpc: String = "2.0",
        val id: String,
        val method: String,
        val params: JsonElement? = null
    ) : McpMessage()

    @Serializable
    @SerialName("response")
    data class Response(
        val jsonrpc: String = "2.0",
        val id: String,
        val result: JsonElement? = null,
        val error: McpRpcError? = null
    ) : McpMessage()

    @Serializable
    @SerialName("notification")
    data class Notification(
        val jsonrpc: String = "2.0",
        val method: String,
        val params: JsonElement? = null
    ) : McpMessage()

    @Serializable
    @SerialName("batch")
    data class Batch(val messages: List<McpMessage>) : McpMessage()
}

@Serializable
data class McpRpcError(
    val code: Int,
    val message: String,
    val data: JsonElement? = null
) {
    companion object {
        const val PARSE_ERROR = -32700
        const val INVALID_REQUEST = -32600
        const val METHOD_NOT_FOUND = -32601
        const val INVALID_PARAMS = -32602
        const val INTERNAL_ERROR = -32603
        const val PERMISSION_DENIED = -32000
        const val TOOL_NOT_FOUND = -32001
        const val RESOURCE_NOT_FOUND = -32002
        const val SESSION_EXPIRED = -32003
        const val CONSENT_REQUIRED = -32004
    }
}
