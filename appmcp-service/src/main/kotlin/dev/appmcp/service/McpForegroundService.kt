package dev.appmcp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import dev.appmcp.core.*
import dev.appmcp.core.model.McpResourceDefinition
import dev.appmcp.core.model.McpToolDefinition
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.McpConsentDialogFactory
import dev.appmcp.permissions.McpPermissionEngine
import dev.appmcp.permissions.McpPermissionPreferences
import dev.appmcp.permissions.db.AuditDatabase
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import timber.log.Timber

/**
 * Base class for apps using AppMCP SDK.
 */
abstract class McpForegroundService : LifecycleService() {

    protected val toolRegistry = McpToolRegistry()
    protected val resourceRegistry = McpResourceRegistry()
    protected val promptRegistry = McpPromptRegistry()

    protected lateinit var sessionManager: McpSessionManager
    protected lateinit var auditLog: McpAuditLog
    protected lateinit var permissionEngine: McpPermissionEngine

    private var mcpServer: McpServer? = null
    private var wakeLockManager: McpWakeLockManager? = null
    private val binder = McpServiceBinder()

    open fun config(): McpServiceConfig = McpServiceConfig()

    abstract fun onRegister()

    override fun onCreate() {
        super.onCreate()
        val cfg = config()

        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())

        val db = AuditDatabase.getInstance(this)
        auditLog = McpAuditLog(db)
        val prefs = McpPermissionPreferences(this)
        val dialogFactory = McpConsentDialogFactory(this)
        permissionEngine = McpPermissionEngine(
            context = this,
            consentDialogFactory = dialogFactory,
            auditLog = auditLog,
            preferences = prefs,
        )
        sessionManager = McpSessionManager(permissionEngine, auditLog)

        onRegister()

        mcpServer = McpServer(
            port = cfg.port,
            toolRegistry = toolRegistry,
            resourceRegistry = resourceRegistry,
            promptRegistry = promptRegistry,
            sessionManager = sessionManager,
            permissionEngine = permissionEngine,
            auditLog = auditLog,
        )

        setupNotificationChannel(cfg)
        startForeground(NOTIFICATION_ID, buildNotification(cfg))

        if (cfg.useWakeLock) {
            wakeLockManager = McpWakeLockManager(this).also { it.acquire() }
        }

        lifecycleScope.launch {
            McpEventBus.events.collect { event ->
                event.resourceUri?.let { resourceRegistry.notifyChange(it) }
            }
        }

        mcpServer!!.start()
        Timber.i("McpForegroundService started on port ${cfg.port}")
    }

    override fun onDestroy() {
        mcpServer?.stop()
        wakeLockManager?.release()
        super.onDestroy()
        Timber.i("McpForegroundService stopped")
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    fun registerTool(
        name: String,
        description: String,
        inputSchema: JsonObject = JsonObject(emptyMap()),
        permission: McpPermission = McpPermission.DATA_READ,
        sensitivity: Sensitivity = Sensitivity.STANDARD,
        requiresExplicitConfirmation: Boolean = false,
        handler: suspend (args: JsonElement, session: McpSession) -> JsonElement,
    ) {
        toolRegistry.register(
            McpToolDefinition(
                name = name,
                description = description,
                inputSchema = inputSchema,
                permission = permission,
                sensitivity = sensitivity,
                requiresExplicitConfirmation = requiresExplicitConfirmation,
                handler = handler,
            )
        )
    }

    fun registerResource(
        uri: String,
        name: String,
        description: String = "",
        mimeType: String = "application/json",
        permission: McpPermission = McpPermission.DATA_READ,
        reader: suspend (uri: String, session: McpSession) -> JsonElement,
    ) {
        resourceRegistry.register(
            McpResourceDefinition(
                uri = uri,
                name = name,
                description = description,
                mimeType = mimeType,
                permission = permission,
                reader = reader,
            )
        )
    }

    private fun setupNotificationChannel(cfg: McpServiceConfig) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                cfg.notificationChannelId,
                "AI Integration",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "AppMCP service active" }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(cfg: McpServiceConfig): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, cfg.notificationChannelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle(cfg.notificationTitle)
            .setContentText("AI tools can access this app")
            .setSmallIcon(cfg.notificationIconRes)
            .setOngoing(true)
            .build()
    }

    inner class McpServiceBinder : Binder() {
        fun getService(): McpForegroundService = this@McpForegroundService
    }

    companion object {
        private const val NOTIFICATION_ID = 7654
    }
}
