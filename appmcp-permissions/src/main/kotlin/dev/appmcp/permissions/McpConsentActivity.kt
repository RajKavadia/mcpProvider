package dev.appmcp.permissions

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import dev.appmcp.annotations.McpPermission
import dev.appmcp.annotations.Sensitivity

class McpConsentActivity : ComponentActivity() {

    companion object {
        private var onDecisionCallback: ((ConsentDecision) -> Unit)? = null

        fun show(
            context: Context,
            permission: McpPermission,
            sensitivity: Sensitivity,
            onDecision: (ConsentDecision) -> Unit
        ) {
            onDecisionCallback = onDecision
            val intent = Intent(context, McpConsentActivity::class.java).apply {
                putExtra("permission", permission.name)
                putExtra("sensitivity", sensitivity.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val permissionName = intent.getStringExtra("permission") ?: return finish()
        val sensitivityName = intent.getStringExtra("sensitivity") ?: return finish()
        
        val permission = McpPermission.valueOf(permissionName)
        val sensitivity = Sensitivity.valueOf(sensitivityName)

        setContent {
            McpConsentBottomSheet(
                permission = permission,
                sensitivity = sensitivity,
                onDecision = { decision ->
                    onDecisionCallback?.invoke(decision)
                    onDecisionCallback = null
                    finish()
                }
            )
        }
    }
}
