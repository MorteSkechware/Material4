package com.lvl3234.material4.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Indica se o brilho neon deve ser desenhado. [Material4Theme] o desliga no perfil reduzido. */
val LocalM4Glow = staticCompositionLocalOf { true }

/** Silhueta do Material 4: topo em cúpula e base firme, como a cabeça do robô. */
fun m4HeadShape(top: Dp, bottom: Dp): Shape =
    RoundedCornerShape(topStart = top, topEnd = top, bottomEnd = bottom, bottomStart = bottom)

/** Animação de espera: o nível sobe e desce por dentro e um trecho aceso gira no contorno. */
internal class Busy(val level: State<Float>, turn: State<Float>) {
    val lit = Lit { trace(turn.value, turn.value + 0.5f, it) }
}

@Composable
internal fun rememberBusy(): Busy {
    val transition = rememberInfiniteTransition(label = "m4_busy")
    val level = transition.animateFloat(0.15f, 0.7f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), "m4_busy_level")
    val turn = transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), "m4_busy_turn")
    return remember(level, turn) { Busy(level, turn) }
}

/**
 * Desenha a assinatura do Material 4 atrás do conteúdo: corpo escuro, [accent] enchendo de baixo
 * para cima até [level] e contorno. O halo aparece com [halo] acima de zero.
 *
 * Com [lit], só esse trecho do contorno acende com [rim]; o resto fica na cor [track].
 */
internal fun Modifier.neonBody(
    shape: Shape,
    body: Color,
    accent: Color,
    rim: Color,
    rimWidth: Dp = 1.5.dp,
    track: Color = Color.Transparent,
    fillAlpha: Float = 1f,
    lit: Lit? = null,
    halo: () -> Float = { 0f },
    level: () -> Float = { 0f }
): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val contour = lit?.let { Contour(path) }
    val segment = Path()
    val liquid = Path()
    val width = rimWidth.toPx()
    onDrawBehind {
        val bright = if (lit != null && contour != null) with(lit) { contour.trace(segment) } else path
        drawHalo(bright, accent, width, halo())
        drawPath(path, body)
        val filled = level()
        if (filled >= 1f) {
            drawPath(path, accent, alpha = fillAlpha)
        } else {
            clipPath(path) { drawPath(liquid.setLiquid(size, filled, WaveHeight.toPx()), accent, alpha = fillAlpha) }
        }
        if (width > 0f) {
            if (lit != null) drawPath(path, track, style = Stroke(width))
            drawPath(bright, rim, style = Stroke(width, cap = StrokeCap.Round))
        }
    }
}

internal val WaveHeight = 3.dp

/** Translúcido, para o texto claro continuar legível enquanto o nível passa por trás dele. */
internal const val ProgressAlpha = 0.28f

/** Traços largos e translúcidos imitam o neon sem o custo de um desfoque real. */
internal fun DrawScope.drawHalo(path: Path, color: Color, width: Float, strength: Float) {
    if (strength <= 0f) return
    val spread = 2.dp.toPx()
    for (layer in 6 downTo 1) {
        val style = Stroke(width + layer * spread, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(path, color, alpha = 0.07f * strength, style = style)
    }
}

/**
 * Base dos botões. Ao tocar, o nível vai de [restLevel] a [pressedLevel]; com [loading], ele mostra
 * [progress] por dentro e no contorno, ou fica girando se a porcentagem não for conhecida. Fora do
 * [loading], o conteúdo troca de cor exatamente na linha do nível, para continuar legível.
 */
@Composable
internal fun LevelButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    loading: Boolean,
    progress: Float?,
    restLevel: Float,
    pressedLevel: Float,
    shape: Shape,
    contentPadding: PaddingValues,
    body: Color,
    accent: Color,
    onAccent: Color,
    contentColor: Color,
    rim: Color,
    rimWidth: Dp = 1.5.dp,
    content: @Composable () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val active = enabled || loading
    val glow = LocalM4Glow.current

    val target = when {
        !active -> 0f
        loading && progress != null -> progress.coerceIn(0f, 1f)
        pressed -> pressedLevel
        else -> restLevel
    }
    val touchLevel = animateFloatAsState(target, Material4Tokens.motion(), label = "m4_level")
    val scale = animateFloatAsState(if (pressed) 0.97f else 1f, Material4Tokens.motion(), label = "m4_scale")
    val halo = animateFloatAsState(
        if (glow && active && (pressed || restLevel > 0f || loading)) 1f else 0f, Material4Tokens.motion(), label = "m4_halo"
    )
    val busy = if (loading && progress == null) rememberBusy() else null
    val level = { busy?.level?.value ?: touchLevel.value }
    val lit = if (loading) remember(busy) { busy?.lit ?: Lit { progress(touchLevel.value, it) } } else null
    val rimColor = when {
        focused -> MaterialTheme.colorScheme.onSurface
        !active -> rim.copy(alpha = rim.alpha * 0.4f)
        pressed || loading -> lerp(accent, Color.White, 0.4f)
        else -> rim
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .neonBody(
                shape, body, accent, rimColor, rimWidth,
                track = MaterialTheme.colorScheme.outline,
                fillAlpha = if (loading) ProgressAlpha else 1f,
                lit = lit,
                halo = { halo.value.coerceIn(0f, 1f) },
                level = level
            )
            .clickable(interactions, indication = null, enabled = enabled && !loading, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        val label = @Composable { color: Color, labelModifier: Modifier ->
            Box(labelModifier.padding(contentPadding), contentAlignment = Alignment.Center) {
                CompositionLocalProvider(LocalContentColor provides color) {
                    ProvideTextStyle(MaterialTheme.typography.labelLarge, content)
                }
            }
        }
        val color = when {
            loading -> MaterialTheme.colorScheme.onSurface
            active -> contentColor
            else -> contentColor.copy(alpha = 0.4f)
        }
        label(color, Modifier)
        if (active && !loading) {
            val liquid = remember { Path() }
            // Cópia só visual do conteúdo, recortada na parte já preenchida.
            label(
                onAccent,
                Modifier
                    .matchParentSize()
                    .clearAndSetSemantics {}
                    .drawWithContent {
                        val wave = liquid.setLiquid(size, level(), WaveHeight.toPx())
                        if (!wave.isEmpty) clipPath(wave) { this@drawWithContent.drawContent() }
                    }
            )
        }
    }
}
