package dev.appmcp.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.json.JsonElement

/**
 * App-internal event bus. Call emit() from anywhere in your app
 * when data changes that AI tools may be subscribed to.
 */
object McpEventBus {
    private val _events = MutableSharedFlow<McpEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<McpEvent> = _events.asSharedFlow()

    suspend fun emit(event: McpEvent) = _events.emit(event)
}

data class McpEvent(
    val type: String,           // e.g. "resource.changed", "tool.result.ready"
    val resourceUri: String?,   // set if a resource changed
    val payload: JsonElement?,  // optional data to attach
    val sessionId: String? = null  // null = broadcast to all sessions
)
