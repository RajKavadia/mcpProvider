package dev.appmcp.testing

import dev.appmcp.core.protocol.McpJson
import dev.appmcp.core.protocol.McpMessage
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.*

/**
 * Test helper that acts as a fake AI tool client.
 */
class FakeMcpClient(private val port: Int = 8765) {
    private val http = OkHttpClient()

    suspend fun initialize(): Boolean {
        val json = McpJson.encodeToString(
            McpMessage.Request.serializer(),
            McpMessage.Request(id = "init-1", method = "initialize")
        )
        val request = Request.Builder()
            .url("http://localhost:$port/mcp/message?sessionId=test-session")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        return http.newCall(request).execute().isSuccessful
    }

    fun callTool(name: String, args: String = "{}"): McpMessage.Response {
        val json = """{"jsonrpc":"2.0","id":"call-1","method":"tools/call","params":{"name":"$name","arguments":$args}}"""
        val request = Request.Builder()
            .url("http://localhost:$port/mcp/message?sessionId=test-session")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()
        val responseBody = http.newCall(request).execute().body?.string() ?: throw Exception("No response body")
        return McpJson.decodeFromString(McpMessage.Response.serializer(), responseBody)
    }
}

object McpAssertions {
    fun assertSuccess(response: McpMessage.Response) {
        assertNull("Expected no error, got: ${response.error}", response.error)
        assertNotNull("Expected result", response.result)
    }

    fun assertError(response: McpMessage.Response, expectedCode: Int? = null) {
        assertNotNull("Expected error", response.error)
        if (expectedCode != null) {
            assertEquals("Expected error code $expectedCode", expectedCode, response.error?.code)
        }
    }
}
