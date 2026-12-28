package com.lvl3234.material4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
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
 * Com [isUninstalling], fica vermelha e esvazia conforme [upgradeProgress] avança.
 */
@Composable
fun NotificationCapsule(
    item: M4NotificationItem,
    tierConfig: DeviceTierConfig,
    onOpen: (M4NotificationItem) -> Unit,
    onDismiss: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    isUpgrading: Boolean = false,
    upgradeProgress: Float? = null,
    isUninstalling: Boolean = false
) {
    val busy = isUpgrading || isUninstalling
    val level = if (busy) shownLevel(upgradeProgress, isUninstalling) else null
    val shape = m4HeadShape(top = 28.dp, bottom = 12.dp)
    Surface(
        onClick = { onOpen(item) },
        shape = shape,
        color = if (busy) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (busy) null else BorderStroke(1.dp, with(MaterialTheme.colorScheme) { if (item.isDevAlert) primary else outline }),
        shadowElevation = if (tierConfig.enableDynamicShadows && !busy) 4.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(if (busy) Modifier.progressBody(rememberProgressLook(level, isUninstalling), shape) else Modifier)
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
                    color = with(MaterialTheme.colorScheme) { if (busy) onSurface else onSurfaceVariant },
                    maxLines = if (tierConfig.isLowSpec) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (level != null) {
                Text("${progressPercent(level)}%", style = MaterialTheme.typography.titleMedium)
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

/** Aviso curto, sem ações. Entra e sai com animação: null ou vazio esconde. */
@Composable
fun NotificationCapsule(message: String?, modifier: Modifier = Modifier) {
    // Guarda o último texto para ele não sumir antes da animação de saída.
    var lastMessage by remember { mutableStateOf("") }
    if (!message.isNullOrBlank()) lastMessage = message

    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        modifier = modifier,
        enter = fadeIn(Material4Tokens.motion()) + scaleIn(Material4Tokens.motion(), initialScale = 0.8f),
        exit = fadeOut(Material4Tokens.motion()) + scaleOut(Material4Tokens.motion(), targetScale = 0.8f)
    ) {
        Surface(
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            shape = m4HeadShape(top = 20.dp, bottom = 9.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {
            Text(
                text = lastMessage,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
