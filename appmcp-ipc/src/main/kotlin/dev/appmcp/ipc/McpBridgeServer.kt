package dev.appmcp.ipc

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import dev.appmcp.core.McpToolRegistry
import dev.appmcp.core.protocol.McpJson
import kotlinx.coroutines.runBlocking
import timber.log.Timber

/**
 * AIDL service for cross-app MCP tool calls.
 */
class McpBridgeServer(private val toolRegistry: McpToolRegistry) : Service() {

    private val binder = object : IMcpBridge.Stub() {
        override fun listTools(): String {
            return McpJson.encodeToString(
                kotlinx.serialization.json.JsonElement.serializer(),
                toolRegistry.list()
            )
        }

        override fun callTool(toolName: String, argsJson: String, callerPackage: String): String {
            val callerUid = android.os.Binder.getCallingUid()
            Timber.d("Cross-app tool call: $toolName from $callerPackage uid=$callerUid")

            if (checkPermission(
                    McpBridgePermission.CROSS_APP_BRIDGE,
                    android.os.Binder.getCallingPid(),
                    callerUid
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                throw SecurityException("Caller lacks CROSS_APP_BRIDGE permission")
            }

            val args = McpJson.parseToJsonElement(argsJson)
            return runBlocking {
                val result = toolRegistry.callDirect(toolName, args)
                McpJson.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), result)
            }
        }

        override fun getSdkVersion(): Int = 1
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
