package dev.appmcp.core

import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpPermissionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.JsonElement
import java.util.UUID

/**
 * Represents one active connection from an AI tool.
 */
class McpSession(
    val id: String = UUID.randomUUID().toString(),
    val permissionEngine: McpPermissionEngine,
    val auditLog: McpAuditLog,
) {
    val scope = CoroutineScope(SupervisorJob())
    private val subscriptions = mutableSetOf<String>()
    private var initialized = false
    private var clientInfo: JsonElement? = null

    // Granted permissions cache for this session (permission → expiry timestamp)
    private val grantedPermissions = mutableMapOf<McpPermission, Long>()

    fun markInitialized(info: JsonElement?) {
        initialized = true
        clientInfo = info
    }

    fun isInitialized() = initialized

    suspend fun requirePermission(
        permission: McpPermission,
        sensitivity: Sensitivity = Sensitivity.STANDARD,
        requireExplicit: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val expiry = grantedPermissions[permission] ?: 0L
        if (expiry > now) return

        val grant = permissionEngine.requestPermission(
            sessionId = id,
            permission = permission,
            sensitivity = sensitivity,
            requireExplicit = requireExplicit
        )

        if (!grant.granted) {
            throw dev.appmcp.core.protocol.McpException(
                dev.appmcp.core.protocol.McpRpcError.PERMISSION_DENIED,
                "User denied permission: $permission"
            )
        }

        grantedPermissions[permission] = now + grant.ttlMs
    }

    fun addSubscription(uri: String) { subscriptions.add(uri) }
    fun isSubscribed(uri: String) = subscriptions.contains(uri)
    fun getSubscriptions(): Set<String> = subscriptions.toSet()

    fun close() {
        scope.cancel()
        grantedPermissions.clear()
    }
}

class McpSessionManager(
    private val permissionEngine: McpPermissionEngine,
    private val auditLog: McpAuditLog,
) {
    private val _sessions = MutableStateFlow<Map<String, McpSession>>(emptyMap())
    val sessions: StateFlow<Map<String, McpSession>> = _sessions.asStateFlow()

    fun createSession(): McpSession {
        val session = McpSession(
            permissionEngine = permissionEngine,
            auditLog = auditLog
        )
        _sessions.value = _sessions.value + (session.id to session)
        return session
    }

    fun closeSession(sessionId: String) {
        _sessions.value[sessionId]?.close()
        _sessions.value = _sessions.value - sessionId
    }

    fun getSession(sessionId: String): McpSession? = _sessions.value[sessionId]

    fun closeAll() {
        _sessions.value.values.forEach { it.close() }
        _sessions.value = emptyMap()
    }
}
