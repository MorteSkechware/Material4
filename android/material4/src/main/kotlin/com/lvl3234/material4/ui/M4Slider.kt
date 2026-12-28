package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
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
            .drawWithCache {
                val shape = m4HeadShape(top = 24.dp, bottom = 10.dp)
                val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
                val fill = Path()
                val stroke = 1.5.dp.toPx()
                val wave = 4.dp.toPx()
                onDrawBehind {
                    drawPath(outline, colors.surfaceContainerHigh)
                    val level = shown.value.coerceIn(0f, 1f)
                    val edge = size.width * level
                    val bend = wave * sin(level * PI.toFloat())
                    fill.reset()
                    fill.moveTo(0f, 0f)
                    for (step in 0..16) {
                        val y = step / 16f
                        fill.lineTo(edge + bend * sin((y * 2f + level * 4f) * PI.toFloat()), y * size.height)
                    }
                    fill.lineTo(0f, size.height)
                    fill.close()
                    clipPath(outline) {
                        scale(if (rtl) -1f else 1f, 1f) { drawPath(fill, colors.primary, alpha = ProgressAlpha + 0.1f) }
                    }
                    drawPath(outline, lerp(colors.outline, lerp(colors.primary, Color.White, 0.4f), level), style = Stroke(stroke))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text("${progressPercent(current)}%", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        }
    }
}
