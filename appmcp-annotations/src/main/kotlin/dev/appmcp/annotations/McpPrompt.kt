package dev.appmcp.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class McpPrompt(
    val name: String,
    val description: String,
)
