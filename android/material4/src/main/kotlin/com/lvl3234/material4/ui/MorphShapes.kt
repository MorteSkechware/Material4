package com.lvl3234.material4.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Formas orgânicas que se transformam umas nas outras: um círculo com [waves] ondas de altura [depth] na borda.
 * Também servem como [Shape] para recortar qualquer conteúdo.
 */
enum class M4MorphShape(private val waves: Int, private val depth: Float) : Shape {
    Circle(0, 0f),
    Pebble(3, 0.09f),
    Clover(4, 0.14f),
    Flower(6, 0.1f),
    Cookie(9, 0.06f),
    Sun(12, 0.05f);

    /** Distância do centro à borda, de 0 a 1, no ângulo dado em radianos. A primeira onda aponta para cima. */
    internal fun radius(angle: Float): Float = (1f + depth * cos(waves * (angle + PI.toFloat() / 2f))) / (1f + depth)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().setMorph(size, this, this, 0f))
}

/** Escreve a forma entre [from] e [to]; [progress] pode passar um pouco de 1 com a mola. */
internal fun Path.setMorph(size: Size, from: M4MorphShape, to: M4MorphShape, progress: Float): Path {
    reset()
    val steps = 120
    for (step in 0 until steps) {
        val angle = step * 2f * PI.toFloat() / steps
        val radius = lerp(from.radius(angle), to.radius(angle), progress)
        val x = size.width / 2f * (1f + radius * cos(angle))
        val y = size.height / 2f * (1f + radius * sin(angle))
        if (step == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
    return this
}

/** Como [neonBody], mas a silhueta vai de [from] a [to] conforme [morph]. */
internal fun Modifier.morphBody(
    from: M4MorphShape,
    to: M4MorphShape,
    body: Color,
    accent: Color,
    rim: Color,
    morph: () -> Float,
    halo: () -> Float,
    level: () -> Float
): Modifier = drawWithCache {
    val path = Path()
    val liquid = Path()
    val width = 1.5.dp.toPx()
    onDrawBehind {
        path.setMorph(size, from, to, morph())
        drawHalo(path, accent, width, halo())
        drawPath(path, body)
        val filled = level()
        if (filled >= 1f) {
            drawPath(path, accent)
        } else {
            clipPath(path) { drawPath(liquid.setLiquid(size, filled, WaveHeight.toPx()), accent) }
        }
        drawPath(path, rim, style = Stroke(width))
    }
}

private val LoadingShapes = listOf(
    M4MorphShape.Flower, M4MorphShape.Pebble, M4MorphShape.Sun, M4MorphShape.Clover, M4MorphShape.Cookie, M4MorphShape.Circle
)

/** Espera curta, sem porcentagem: uma forma neon que gira e se transforma, enchendo e esvaziando por dentro. */
@Composable
fun M4LoadingIndicator(modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val accent = MaterialTheme.colorScheme.primary
    val body = MaterialTheme.colorScheme.surfaceContainerHigh
    val glow = LocalM4Glow.current
    val transition = rememberInfiniteTransition(label = "m4_loading")
    val phase by transition.animateFloat(
        0f, LoadingShapes.size.toFloat(), infiniteRepeatable(tween(LoadingShapes.size * 700, easing = LinearEasing)), "m4_loading_phase"
    )
    Spacer(
        modifier
            .progressSemantics()
            .size(size)
            .drawWithCache {
                val path = Path()
                val liquid = Path()
                val width = 2.dp.toPx()
                onDrawBehind {
                    val index = floor(phase).toInt() % LoadingShapes.size
                    val morph = FastOutSlowInEasing.transform(phase - floor(phase))
                    path.setMorph(this.size, LoadingShapes[index], LoadingShapes[(index + 1) % LoadingShapes.size], morph)
                    val level = 0.5f - 0.3f * cos(phase * PI.toFloat())
                    // O giro completa voltas inteiras no ciclo, para não saltar ao recomeçar.
                    val degrees = phase / LoadingShapes.size * 360f
                    rotate(degrees) { if (glow) drawHalo(path, accent, width, 1f) }
                    rotate(degrees) {
                        drawPath(path, body)
                        clipPath(path) {
                            // Desfaz o giro por dentro: o líquido fica sempre na horizontal.
                            rotate(-degrees) { drawPath(liquid.setLiquid(this.size, level, width * 1.5f), accent) }
                        }
                        drawPath(path, lerp(accent, Color.White, 0.6f), style = Stroke(width))
                    }
                }
            }
    )
}
