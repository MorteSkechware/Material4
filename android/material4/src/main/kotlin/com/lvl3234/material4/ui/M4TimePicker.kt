package com.lvl3234.material4.ui

import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R
import java.text.DateFormatSymbols
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Escolha de hora: um anel que acende até o ponto escolhido. Tocar na hora ou nos minutos diz o que o anel muda.
 * O anel dá uma volta por dia nas horas e uma volta por hora nos minutos.
 */
@Composable
fun M4TimePicker(hour: Int, minute: Int, onChange: (hour: Int, minute: Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    var editingMinute by rememberSaveable { mutableStateOf(false) }
    val steps = if (editingMinute) 60 else 24
    val value = if (editingMinute) minute else hour
    val shown = animateFloatAsState(value / steps.toFloat(), Material4Tokens.motion(), label = "m4_dial")
    val glow = LocalM4Glow.current
    val pick by rememberUpdatedState { point: Offset, size: IntSize ->
        val picked = dialValue(point.x - size.width / 2f, point.y - size.height / 2f, steps)
        if (picked != value) { if (editingMinute) onChange(hour, picked) else onChange(picked, minute) }
    }
    Box(
        modifier
            .size(260.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // No meio ficam os números. Só o anel gira.
                    if ((down.position - Offset(size.width / 2f, size.height / 2f)).getDistance() < size.width * 0.3f) return@awaitEachGesture
                    down.consume()
                    pick(down.position, size)
                    drag(down.id) { it.consume(); pick(it.position, size) }
                }
            }
            .drawBehind {
                val ring = 22.dp.toPx()
                val inset = ring
                val arc = Size(size.width - inset * 2, size.height - inset * 2)
                val turn = shown.value * 360f
                drawArc(colors.surfaceContainerHigh, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(ring))
                if (glow) drawArc(colors.primary.copy(alpha = 0.18f), -90f, turn, false, Offset(inset, inset), arc, style = Stroke(ring * 1.6f, cap = StrokeCap.Round))
                drawArc(colors.primary, -90f, turn, false, Offset(inset, inset), arc, style = Stroke(ring, cap = StrokeCap.Round))
                val angle = (turn - 90f) * PI.toFloat() / 180f
                drawCircle(colors.onSurface, ring * 0.36f, center + Offset(cos(angle), sin(angle)) * (arc.width / 2f))
            },
        contentAlignment = Alignment.Center
    ) {
        val is24 = DateFormat.is24HourFormat(LocalContext.current)
        val hourText = if (is24) "%02d".format(hour) else "${(hour + 11) % 12 + 1}"
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimePart(hourText, stringResource(R.string.m4_hour), hour, 23, !editingMinute, { editingMinute = false }) { onChange(it, minute) }
                Text(":", style = MaterialTheme.typography.displayMedium, color = colors.onSurfaceVariant)
                TimePart("%02d".format(minute), stringResource(R.string.m4_minute), minute, 59, editingMinute, { editingMinute = true }) { onChange(hour, it) }
            }
            if (!is24) Text(DateFormatSymbols.getInstance().amPmStrings[hour / 12], color = colors.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TimePart(text: String, label: String, value: Int, max: Int, selected: Boolean, onClick: () -> Unit, onSet: (Int) -> Unit) {
    val color by animateColorAsState(with(MaterialTheme.colorScheme) { if (selected) primary else onSurface }, Material4Tokens.effects(), label = "m4_time_part")
    Text(
        text,
        Modifier
            .clip(m4Shape(16.dp))
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .semantics {
                contentDescription = "$label: $text"
                // Para mudar o valor sem girar o anel.
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..max.toFloat(), max - 1)
                setProgress { onSet(it.roundToInt().coerceIn(0, max)); true }
            }
            .padding(horizontal = 6.dp),
        color = color, style = MaterialTheme.typography.displayMedium
    )
}

/** Valor, de 0 a [steps] - 1, para um ponto em volta do centro. Zero fica em cima e cresce no sentido do relógio. */
internal fun dialValue(x: Float, y: Float, steps: Int): Int {
    val turn = (atan2(x, -y) / (2 * PI)).let { if (it < 0) it + 1 else it }
    return (turn * steps).roundToInt() % steps
}
