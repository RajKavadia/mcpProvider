package dev.appmcp.permissions

import android.content.Context
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class PermissionGrant(
    val granted: Boolean,
    val ttlMs: Long = 0L
)

class McpPermissionEngine(
    private val context: Context,
    private val consentDialogFactory: McpConsentDialogFactory,
    private val auditLog: McpAuditLog,
    private val preferences: McpPermissionPreferences,
) {
    companion object {
        const val SESSION_TTL_MS = 30 * 60 * 1_000L
        const val ALWAYS_TTL_MS = Long.MAX_VALUE / 2
    }

    suspend fun requestPermission(
        sessionId: String,
        permission: McpPermission,
        sensitivity: Sensitivity,
        requireExplicit: Boolean,
    ): PermissionGrant = withContext(Dispatchers.Main) {

        val stored = preferences.getGrant(permission)
        if (stored == McpPermissionPreferences.GRANT_ALWAYS && !requireExplicit) {
            return@withContext PermissionGrant(granted = true, ttlMs = ALWAYS_TTL_MS)
        }

        val decision = consentDialogFactory.show(
            permission = permission,
            sensitivity = sensitivity,
        )

        when (decision) {
            ConsentDecision.DENY -> {
                auditLog.record(permission = permission, granted = false, sessionId = sessionId)
                PermissionGrant(granted = false)
            }
            ConsentDecision.ALLOW_ONCE -> {
                if (sensitivity == Sensitivity.HIGH) {
                    val biometricOk = requestBiometric()
                    if (!biometricOk) return@withContext PermissionGrant(granted = false)
                }
                auditLog.record(permission = permission, granted = true, sessionId = sessionId, ttlMs = 0)
                PermissionGrant(granted = true, ttlMs = 0)
            }
            ConsentDecision.ALLOW_SESSION -> {
                if (sensitivity == Sensitivity.HIGH) {
                    val biometricOk = requestBiometric()
                    if (!biometricOk) return@withContext PermissionGrant(granted = false)
                }
                auditLog.record(permission = permission, granted = true, sessionId = sessionId, ttlMs = SESSION_TTL_MS)
                PermissionGrant(granted = true, ttlMs = SESSION_TTL_MS)
            }
            ConsentDecision.ALLOW_ALWAYS -> {
                if (sensitivity == Sensitivity.HIGH) {
                    val biometricOk = requestBiometric()
                    if (!biometricOk) return@withContext PermissionGrant(granted = false)
                }
                preferences.setGrant(permission, McpPermissionPreferences.GRANT_ALWAYS)
                auditLog.record(permission = permission, granted = true, sessionId = sessionId, ttlMs = ALWAYS_TTL_MS)
                PermissionGrant(granted = true, ttlMs = ALWAYS_TTL_MS)
            }
        }
    }

    private suspend fun requestBiometric(): Boolean = suspendCancellableCoroutine { cont ->
        val activity = context as? FragmentActivity ?: run {
            cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = cont.resume(true)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = cont.resume(false)
            override fun onAuthenticationFailed() = cont.resume(false)
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("AI Tool Access")
            .setSubtitle("Confirm to allow access to sensitive data")
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(info)
    }
}

enum class ConsentDecision { DENY, ALLOW_ONCE, ALLOW_SESSION, ALLOW_ALWAYS }
