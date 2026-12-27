package com.lvl3234.material4.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** Escolhe qual trecho do contorno fica aceso. */
internal fun interface Lit {
    fun Contour.trace(target: Path): Path
}

/** Mede [path] a partir do meio da base, para iluminar só um trecho dele. */
internal class Contour(private val path: Path) {
    private val measure = PathMeasure().apply { setPath(path, forceClosed = true) }
    private val length = measure.length
    private val origin = path.getBounds().let { bounds ->
        val base = Offset(bounds.center.x, bounds.bottom)
        (0 until SAMPLES).map { it * length / SAMPLES }.minByOrNull { (measure.getPosition(it) - base).getDistance() } ?: 0f
    }

    /** Metade da base, em voltas: até aqui o trecho aceso seria só uma linha reta. */
    private val base = path.getBounds().let { bounds ->
        val edge = bounds.bottom - bounds.height * 0.02f
        (0..SAMPLES / 2).firstOrNull { measure.getPosition((origin + it * length / SAMPLES) % length).y < edge } ?: 0
    } / SAMPLES.toFloat()

    /**
     * Trecho aceso para [progress] de 0 a 1: sobe pelos dois lados e se fecha no topo.
     * A base acende logo no começo, para o progresso aparecer sempre nas curvas da peça.
     */
    fun progress(progress: Float, target: Path): Path {
        val value = progress.coerceIn(0f, 1f)
        val half = base * (value / BASE_LIT_AT).coerceAtMost(1f) + (0.5f - base) * value
        return trace(-half, half, target)
    }

    /** Escreve em [target] o trecho entre [from] e [to], em voltas. Uma volta ou mais devolve tudo. */
    fun trace(from: Float, to: Float, target: Path): Path {
        target.reset()
        val span = to - from
        if (span <= 0f) return target
        if (span >= 0.999f) return target.apply { addPath(path) }
        val turns = from + origin / length
        val start = (turns - floor(turns)) * length
        val end = start + span * length
        measure.getSegment(start, minOf(end, length), target, startWithMoveTo = true)
        if (end > length) measure.getSegment(0f, end - length, target, startWithMoveTo = true)
        return target
    }

    private companion object {
        const val SAMPLES = 240
        const val BASE_LIT_AT = 0.04f
    }
}

/**
 * Líquido até [level], com a superfície em onda. A onda anda conforme o nível muda e some nas
 * pontas, para que vazio e cheio fiquem exatos.
 */
internal fun Path.setLiquid(size: Size, level: Float, amplitude: Float, top: Float = 0f): Path {
    reset()
    val filled = level.coerceIn(0f, 1f)
    if (filled <= 0f) return this
    val surface = top + (size.height - top) * (1f - filled)
    val height = amplitude * sin(filled * PI.toFloat())
    val steps = 24
    moveTo(0f, size.height)
    for (step in 0..steps) {
        val x = step / steps.toFloat()
        lineTo(x * size.width, surface + height * sin((x * 3f + filled * 4f) * PI.toFloat()))
    }
    lineTo(size.width, size.height)
    close()
    return this
}
