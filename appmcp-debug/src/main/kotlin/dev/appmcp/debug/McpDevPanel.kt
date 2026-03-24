package dev.appmcp.debug

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.appmcp.core.McpSessionManager
import dev.appmcp.permissions.McpAuditLog
import dev.appmcp.permissions.db.AuditEntryEntity

/**
 * Debug-only overlay showing live session state and audit trail.
 */
@Composable
fun McpDevPanel(
    sessionManager: McpSessionManager,
    auditLog: McpAuditLog,
) {
    val sessions by sessionManager.sessions.collectAsState()
    var auditEntries by remember { mutableStateOf<List<AuditEntryEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        auditEntries = auditLog.getRecent(50)
    }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Text("MCP Dev Panel", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))

        Text("Active sessions: ${sessions.size}", style = MaterialTheme.typography.bodySmall)
        sessions.keys.forEach { id ->
            Text("  • ${id.take(8)}...", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(12.dp))
        Text("Recent audit entries:", style = MaterialTheme.typography.bodySmall)
        LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
            items(auditEntries) { entry ->
                val color = if (entry.granted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                Text(
                    text = "[${entry.permission}] ${entry.toolName ?: entry.resourceUri ?: "-"} → ${if (entry.granted) "GRANTED" else "DENIED"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = color,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
