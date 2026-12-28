package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Ajuste de 0 a 1 sem trilho nem bolinha: a própria peça enche até o dedo, com a borda em onda. */
@Composable
fun M4Slider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val current = if (value.isNaN()) 0f else value.coerceIn(0f, 1f)
    val shown = animateFloatAsState(current, Material4Tokens.motion(), label = "m4_slider")
    var width by remember { mutableIntStateOf(1) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val change by rememberUpdatedState(onValueChange)
    val latest by rememberUpdatedState(current)
    // O arraste soma sobre a posição do dedo, sem esperar a tela redesenhar com o valor novo.
    val dragged = remember { floatArrayOf(0f) }
    val fill = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clearAndSetSemantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(current, 0f..1f)
                setProgress { change(it.coerceIn(0f, 1f)); true }
            }
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .pointerInput(rtl) {
                detectTapGestures { change((if (rtl) size.width - it.x else it.x) / size.width) }
            }
            .draggable(
                state = rememberDraggableState { delta ->
                    dragged[0] += delta / width
                    change(dragged[0].coerceIn(0f, 1f))
                },
                orientation = Orientation.Horizontal,
                reverseDirection = rtl,
                onDragStarted = { dragged[0] = latest }
            )
            .clip(m4Shape(20.dp))
            .background(colors.surfaceContainerHigh)
            .drawBehind { drawPath(fill.setFill(size, shown.value, rtl), colors.primary) },
        contentAlignment = Alignment.CenterStart
    ) {
        val labels = @Composable { color: Color, labelModifier: Modifier ->
            Row(labelModifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = color)
                Text("${progressPercent(current)}%", style = MaterialTheme.typography.titleSmall, color = color)
            }
        }
        labels(colors.onSurface, Modifier)
        // Cópia recortada na parte cheia, para o texto trocar de cor exatamente na onda.
        labels(
            colors.onPrimary,
            Modifier.matchParentSize().drawWithContent {
                clipPath(fill.setFill(size, shown.value, rtl)) { this@drawWithContent.drawContent() }
            }
        )
    }
}

/** Área cheia até [level], com a borda em onda. A onda some nas pontas, para vazio e cheio ficarem exatos. */
private fun Path.setFill(size: Size, level: Float, rtl: Boolean): Path {
    reset()
    val filled = level.coerceIn(0f, 1f)
    val bend = size.height * 0.07f * sin(filled * PI.toFloat())
    fun x(value: Float) = if (rtl) size.width - value else value
    moveTo(x(0f), 0f)
    for (step in 0..16) {
        val y = step / 16f
        lineTo(x(size.width * filled + bend * sin((y * 2f + filled * 4f) * PI.toFloat())), y * size.height)
    }
    lineTo(x(0f), size.height)
    close()
    return this
}
