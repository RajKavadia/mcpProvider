package dev.appmcp.permissions

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.appmcp.annotations.McpPermission
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mcp_permissions")

class McpPermissionPreferences(private val context: Context) {

    companion object {
        const val GRANT_UNKNOWN = "UNKNOWN"
        const val GRANT_ALWAYS = "ALWAYS"
        const val GRANT_DENY = "DENY"
    }

    suspend fun getGrant(permission: McpPermission): String {
        val key = stringPreferencesKey(permission.name)
        return context.dataStore.data.map { it[key] ?: GRANT_UNKNOWN }.first()
    }

    suspend fun setGrant(permission: McpPermission, value: String) {
        val key = stringPreferencesKey(permission.name)
        context.dataStore.edit { it[key] = value }
    }
}
