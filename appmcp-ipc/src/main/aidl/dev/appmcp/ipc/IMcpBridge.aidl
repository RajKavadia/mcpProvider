// IMcpBridge.aidl
package dev.appmcp.ipc;

interface IMcpBridge {
    String listTools();
    String callTool(String toolName, String argsJson, String callerPackage);
    int getSdkVersion();
}

// McpBridgePermission.kt (in a separate Kotlin file)
package dev.appmcp.ipc

object McpBridgePermission {
    const val CROSS_APP_BRIDGE = "dev.appmcp.permission.CROSS_APP_BRIDGE"
}
