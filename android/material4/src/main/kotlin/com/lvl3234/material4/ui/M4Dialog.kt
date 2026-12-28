package com.lvl3234.material4.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lvl3234.material4.R

/**
 * Diálogo de confirmação. Quem chama controla [visible] e o atualiza em [onConfirm] e [onDismiss].
 *
 * @param destructive usa a cor de erro na ação de confirmar.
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
    BaseDialog(title, message, onDismiss) {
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
    BaseDialog(title, message, onDismiss) { M4Button(buttonText, onDismiss) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaseDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        val colors = MaterialTheme.colorScheme
        val scale = remember { Animatable(0.9f) }
        LaunchedEffect(Unit) { scale.animateTo(1f, Material4Tokens.motion()) }

        Column(
            modifier = Modifier
                .widthIn(min = 260.dp, max = 480.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .background(colors.surfaceContainerHigh, m4Shape(32.dp))
                .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                title,
                Modifier.semantics { heading() },
                color = colors.onSurface,
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                message,
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) { actions() }
        }
    }
}
