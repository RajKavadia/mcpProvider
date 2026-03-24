package dev.appmcp.service

import android.content.Context
import android.os.PowerManager
import timber.log.Timber

/**
 * Configuration passed to McpForegroundService at startup.
 */
data class McpServiceConfig(
    val port: Int = 8765,
    val notificationChannelId: String = "mcp_service",
    val notificationTitle: String = "AI integration active",
    val notificationIconRes: Int = android.R.drawable.ic_dialog_info,
    val useWakeLock: Boolean = true,
    val maxSessions: Int = 5,
    val enableSse: Boolean = true,
    val enableWebSocket: Boolean = true,
)

class McpWakeLockManager(context: Context) {
    private val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var wakeLock: PowerManager.WakeLock? = null

    fun acquire() {
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "AppMCP::McpWakeLock"
        ).also {
            it.acquire(30 * 60 * 1_000L)
            Timber.d("WakeLock acquired")
        }
    }

    fun release() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
                Timber.d("WakeLock released")
            }
        }
        wakeLock = null
    }
}
