package com.lvl3234.material4.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
 * Com [isUpgrading], a própria cápsula enche e o contorno acende até [upgradeProgress], ou gira se for null.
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
    val shape = m4HeadShape(top = 28.dp, bottom = 12.dp)
    Surface(
        onClick = { onOpen(item) },
        shape = shape,
        color = if (isUpgrading) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (isUpgrading) null else BorderStroke(1.dp, with(MaterialTheme.colorScheme) { if (item.isDevAlert) primary else outline }),
        shadowElevation = if (tierConfig.enableDynamicShadows && !isUpgrading) 4.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(if (isUpgrading) Modifier.progressBody(upgradeProgress, shape, MaterialTheme.colorScheme.surfaceContainerHigh) else Modifier)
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
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    // Sobre o líquido, o cinza do texto secundário perderia contraste.
                    color = with(MaterialTheme.colorScheme) { if (isUpgrading) onSurface else onSurfaceVariant },
                    maxLines = if (tierConfig.isLowSpec) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isUpgrading && upgradeProgress != null) {
                Text("${progressPercent(upgradeProgress.coerceIn(0f, 1f))}%", style = MaterialTheme.typography.titleMedium)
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
