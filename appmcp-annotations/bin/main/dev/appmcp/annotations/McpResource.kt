package dev.appmcp.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class McpResource(
    val uri: String,
    val name: String,
    val description: String,
    val mimeType: String = "application/json",
    val permission: McpPermission = McpPermission.DATA_READ,
)
