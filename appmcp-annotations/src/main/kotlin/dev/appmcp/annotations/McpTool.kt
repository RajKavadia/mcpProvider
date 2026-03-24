package dev.appmcp.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class McpTool(
    val name: String,
    val description: String,
    val permission: McpPermission = McpPermission.DATA_READ,
    val sensitivity: Sensitivity = Sensitivity.STANDARD,
    val requiresExplicitConfirmation: Boolean = false,
)
