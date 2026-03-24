package dev.appmcp.permissions

import dev.appmcp.annotations.McpPermission
import dev.appmcp.permissions.db.AuditDatabase
import dev.appmcp.permissions.db.AuditEntryEntity
import kotlinx.serialization.json.JsonElement
import timber.log.Timber
import java.security.MessageDigest

/**
 * Append-only, hash-chained audit log.
 * Each entry's prevHash links to the SHA-256 of the previous entry,
 * making tampering detectable.
 */
class McpAuditLog(private val db: AuditDatabase) {

    suspend fun record(
        permission: McpPermission? = null,
        toolName: String? = null,
        args: JsonElement? = null,
        resourceUri: String? = null,
        granted: Boolean,
        sessionId: String = "",
        ttlMs: Long = 0L,
    ) {
        val prevHash = db.auditDao().getLastHash() ?: "GENESIS"
        val argsHash = args?.let { sha256(it.toString()) }
        val entry = AuditEntryEntity(
            timestamp = System.currentTimeMillis(),
            sessionId = sessionId,
            toolName = toolName,
            resourceUri = resourceUri,
            permission = permission?.name ?: "",
            granted = granted,
            ttlMs = ttlMs,
            argsHash = argsHash,
            prevHash = prevHash
        )
        db.auditDao().insert(entry)
        Timber.d("Audit: ${entry.permission} granted=$granted tool=$toolName")
    }

    suspend fun getRecent(limit: Int = 100) = db.auditDao().getRecent(limit)
    suspend fun getBySession(sessionId: String) = db.auditDao().getBySession(sessionId)

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
