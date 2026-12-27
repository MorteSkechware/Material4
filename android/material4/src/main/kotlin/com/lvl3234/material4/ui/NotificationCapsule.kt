package com.lvl3234.material4.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R
import com.lvl3234.material4.state.DeviceTierConfig

data class M4NotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val isDevAlert: Boolean = false
)

/**
 * Notificação em cápsula: tocar abre, o "×" dispensa. Alertas de dev têm contorno na cor primária.
 * Sem [onDismiss], o "×" não aparece.
 * Com [isUpgrading], mostra [upgradeProgress] logo abaixo do título; null deixa a barra indeterminada.
 */
@Composable
fun NotificationCapsule(
    item: M4NotificationItem,
    tierConfig: DeviceTierConfig,
    onOpen: (M4NotificationItem) -> Unit,
    onDismiss: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    isUpgrading: Boolean = false,
    upgradeProgress: Float? = null
) {
    Surface(
        onClick = { onOpen(item) },
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (item.isDevAlert) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        shadowElevation = if (tierConfig.enableDynamicShadows) 4.dp else 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = if (onDismiss != null) 4.dp else 20.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (item.isDevAlert) {
                    Text(
                        text = stringResource(R.string.m4_notification_dev),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(text = item.title, style = MaterialTheme.typography.titleSmall)
                Material4UpgradeProgress(isUpgrading, upgradeProgress, Modifier.padding(vertical = 8.dp))
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (tierConfig.isLowSpec) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onDismiss != null) {
                val dismissLabel = stringResource(R.string.m4_notification_dismiss, item.title)
                IconButton(
                    onClick = { onDismiss(item.id) },
                    modifier = Modifier.semantics { contentDescription = dismissLabel }
                ) {
                    Text("×", style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics {})
                }
            }
        }
    }
}
