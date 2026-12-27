package com.lvl3234.material4.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

private val DialogShape = RoundedCornerShape(24.dp)

/**
 * Diálogo de confirmação. Quem chama controla [visible] e o atualiza em [onConfirm] e [onDismiss].
 *
 * @param destructive pinta a ação de confirmar com a cor de erro do tema.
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

    val confirmColor = with(MaterialTheme.colorScheme) { if (destructive) error else primary }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onConfirm, colors = ButtonDefaults.textButtonColors(contentColor = confirmColor)) {
                Text(confirmText)
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(dismissText) } }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onDismiss) { Text(buttonText) } }
    )
}
