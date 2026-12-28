package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Download no próprio ícone do app: ele começa apagado, em cinza, e as cores enchem de baixo para cima
 * enquanto o contorno acende. Com [isUninstalling], o contorno fica vermelho e tudo faz o inverso.
 *
 * @param progress de 0 a 1, ou null enquanto a porcentagem ainda não é conhecida.
 * @param label nome do app, lido pelo leitor de tela.
 * @param icon desenho do app. Deve ocupar todo o espaço que recebe.
 */
@Composable
fun AppIconProgress(
    progress: Float?,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    isUninstalling: Boolean = false,
    icon: @Composable () -> Unit
) {
    val value = shownLevel(progress, isUninstalling)
    val look = rememberProgressLook(value, isUninstalling)
    Box(
        modifier = modifier
            .clearAndSetSemantics {
                contentDescription = label
                progressBarRangeInfo =
                    if (value != null) ProgressBarRangeInfo(value, 0f..1f) else ProgressBarRangeInfo.Indeterminate
            }
            .size(size)
            .progressBody(look, m4HeadShape(top = size * 0.42f, bottom = size * 0.2f))
            .fillWithColor(look.level)
            .padding(size * 0.17f),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) { icon() }
}

/** Desenha o conteúdo apagado e, até [level], com as cores originais. */
private fun Modifier.fillWithColor(level: () -> Float): Modifier = drawWithCache {
    val bounds = Rect(0f, 0f, size.width, size.height)
    val faded = Paint().apply {
        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        alpha = 0.4f
    }
    val liquid = Path()
    onDrawWithContent {
        val filled = level()
        if (filled < 1f) {
            drawContext.canvas.saveLayer(bounds, faded)
            drawContent()
            drawContext.canvas.restore()
        }
        if (filled >= 1f) {
            drawContent()
        } else if (filled > 0f) {
            clipPath(liquid.setLiquid(Size(size.width, size.height), filled, WaveHeight.toPx())) {
                this@onDrawWithContent.drawContent()
            }
        }
    }
}
