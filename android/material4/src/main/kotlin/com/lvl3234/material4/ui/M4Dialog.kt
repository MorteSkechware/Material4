package com.lvl3234.material4.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lvl3234.material4.R

/**
 * Diálogo de confirmação. Quem chama controla [visible] e o atualiza em [onConfirm] e [onDismiss].
 *
 * @param destructive usa a cor de erro no contorno e na ação de confirmar.
 */
@Composable
fun M4ConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmText: String = stringResource(R.string.m4_dialog_confirm),
    dismissText: String = stringResource(R.string.m4_dialog_cancel),
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    NeonDialog(title, message, destructive, onDismiss) {
        M4Button(dismissText, onDismiss, style = M4ButtonStyle.Text)
        M4Button(confirmText, onConfirm, destructive = destructive)
    }
}

/** Diálogo informativo com uma única ação. */
@Composable
fun M4MessageDialog(
    visible: Boolean,
    title: String,
    message: String,
    buttonText: String = stringResource(R.string.m4_dialog_ok),
    onDismiss: () -> Unit
) {
    if (!visible) return
    NeonDialog(title, message, destructive = false, onDismiss) { M4Button(buttonText, onDismiss) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeonDialog(
    title: String,
    message: String,
    destructive: Boolean,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val colors = MaterialTheme.colorScheme
        val accent = if (destructive) colors.error else colors.primary
        val glow = LocalM4Glow.current
        val scale = remember { Animatable(0.9f) }
        LaunchedEffect(Unit) { scale.animateTo(1f, Material4Tokens.motion()) }

        Column(
            modifier = Modifier
                // Folga para o halo não ser cortado pela janela do diálogo.
                .padding(10.dp)
                .widthIn(min = 260.dp, max = 480.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .neonBody(
                    shape = m4HeadShape(top = 44.dp, bottom = 16.dp),
                    body = colors.surfaceContainer,
                    accent = accent,
                    rim = lerp(accent, Color.White, 0.4f),
                    halo = { if (glow) 1f else 0f }
                )
                .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                title,
                Modifier.semantics { heading() },
                color = colors.onSurface,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                message,
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) { actions() }
        }
    }
}
