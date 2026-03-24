package dev.appmcp.permissions

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class McpConsentDialogFactory(private val context: Context) {

    suspend fun show(
        permission: McpPermission,
        sensitivity: Sensitivity,
    ): ConsentDecision = suspendCancellableCoroutine { cont ->
        McpConsentActivity.show(
            context = context,
            permission = permission,
            sensitivity = sensitivity,
            onDecision = { decision -> cont.resume(decision) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McpConsentBottomSheet(
    permission: McpPermission,
    sensitivity: Sensitivity,
    onDecision: (ConsentDecision) -> Unit,
) {
    val title = when (sensitivity) {
        Sensitivity.STANDARD -> "AI tool is requesting access"
        Sensitivity.ELEVATED -> "AI tool wants sensitive data"
        Sensitivity.HIGH -> "High-risk access requested"
    }
    val permissionLabel = permission.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }

    ModalBottomSheet(onDismissRequest = { onDecision(ConsentDecision.DENY) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Permission: $permissionLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (sensitivity == Sensitivity.HIGH) {
                Spacer(Modifier.height(8.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        text = "This action requires biometric confirmation.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = { onDecision(ConsentDecision.ALLOW_ONCE) }, modifier = Modifier.fillMaxWidth()) {
                Text("Allow once")
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { onDecision(ConsentDecision.ALLOW_SESSION) }, modifier = Modifier.fillMaxWidth()) {
                Text("Allow for this session")
            }
            if (sensitivity != Sensitivity.HIGH) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onDecision(ConsentDecision.ALLOW_ALWAYS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Always allow")
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { onDecision(ConsentDecision.DENY) }, modifier = Modifier.fillMaxWidth()) {
                Text("Deny", color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
