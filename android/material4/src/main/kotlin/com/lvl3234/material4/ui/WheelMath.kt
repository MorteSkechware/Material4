package com.lvl3234.material4.ui

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil

/** Um lugar na roda: qual app ele mostra e o ângulo a partir do topo, em graus, no sentido horário. */
internal data class WheelSlot(val appIndex: Int, val angle: Float)

/**
 * Distribui até [maxVisible] apps em círculo. [position] é o índice, possivelmente fracionário,
 * do app no topo. Com mais apps do que lugares, eles entram e saem pela base ao girar.
 */
internal fun wheelSlots(position: Float, appCount: Int, maxVisible: Int): List<WheelSlot> {
    val slots = minOf(appCount, maxVisible)
    if (slots <= 0) return emptyList()
    val step = 360f / slots
    val first = ceil(position - slots / 2f).toInt()
    return List(slots) { i ->
        val index = first + i
        WheelSlot(appIndex = index.mod(appCount), angle = (index - position) * step)
    }
}

/** Ângulo percorrido, em graus, quando o dedo vai de (x0, y0) a (x1, y1) em volta do centro. */
internal fun sweepDegrees(x0: Float, y0: Float, x1: Float, y1: Float): Float {
    val delta = (atan2(y1, x1) - atan2(y0, x0)) * 180f / PI.toFloat()
    return when {
        delta > 180f -> delta - 360f
        delta < -180f -> delta + 360f
        else -> delta
    }
}
