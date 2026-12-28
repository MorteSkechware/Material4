package com.lvl3234.material4.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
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
 * Notificação em cápsula: tocar abre, o "×" dispensa. É translúcida e não tem contorno.
 * Sem [onDismiss], o "×" não aparece.
 *
 * @param icon desenho pequeno à esquerda. O padrão é o robô, ou o símbolo de código em alertas de dev.
 */
@Composable
fun NotificationCapsule(
    item: M4NotificationItem,
    tierConfig: DeviceTierConfig,
    onOpen: (M4NotificationItem) -> Unit,
    onDismiss: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = { CapsuleIcon(if (item.isDevAlert) R.drawable.m4_ic_dev_tile else R.drawable.m4_ic_head) }
) {
    Surface(
        onClick = { onOpen(item) },
        shape = m4HeadShape(top = 24.dp, bottom = 10.dp),
        color = capsuleColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = if (onDismiss != null) 4.dp else 16.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(IconSize), propagateMinConstraints = true) { icon() }
            Column(modifier = Modifier.weight(1f)) {
                if (item.isDevAlert) {
                    Text(
                        text = stringResource(R.string.m4_notification_dev),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text(text = item.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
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

/** Aviso curto, sem ações, no mesmo estilo. Entra e sai com animação: null ou vazio esconde. */
@Composable
fun NotificationCapsule(
    message: String?,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = { CapsuleIcon(R.drawable.m4_ic_head) }
) {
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
            color = capsuleColor(),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(IconSize), propagateMinConstraints = true) { icon() }
                Text(lastMessage, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private val IconSize = 28.dp

/** Translúcida o bastante para ver a tela atrás, sem perder a leitura do texto por cima. */
@Composable
private fun capsuleColor(): Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f)

@Composable
private fun CapsuleIcon(@DrawableRes drawable: Int) {
    Icon(
        painter = painterResource(drawable),
        contentDescription = null,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), m4HeadShape(top = 12.dp, bottom = 6.dp))
            .padding(5.dp),
        tint = MaterialTheme.colorScheme.primary
    )
}
