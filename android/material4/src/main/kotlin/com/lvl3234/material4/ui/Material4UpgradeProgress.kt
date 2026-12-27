package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Barra de progresso do upgrade. Não ocupa espaço quando [isUpgrading] é false.
 *
 * @param progress de 0 a 1, ou null enquanto a porcentagem ainda não é conhecida.
 */
@Composable
fun Material4UpgradeProgress(
    isUpgrading: Boolean,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    if (!isUpgrading) return

    if (progress != null) {
        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = modifier.fillMaxWidth())
    } else {
        LinearProgressIndicator(modifier.fillMaxWidth())
    }
}
