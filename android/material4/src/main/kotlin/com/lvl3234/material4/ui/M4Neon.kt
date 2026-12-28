package com.lvl3234.material4.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Indica se o brilho neon deve ser desenhado. [Material4Theme] o desliga no perfil reduzido. */
val LocalM4Glow = staticCompositionLocalOf { true }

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
 * Progresso do Material 4 atrás do conteúdo: corpo escuro, [accent] enchendo de baixo para cima até
 * [level] e contorno. O halo aparece com [halo] acima de zero.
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
        drawPath(path, color, alpha = 0.045f * strength, style = style)
    }
}

/**
 * Base dos botões: cor lisa, sem contorno. Ao tocar, afunda de leve e os cantos ficam mais firmes.
 * Com [loading], mostra [progress] por dentro e no contorno, ou fica girando se a porcentagem não for conhecida.
 *
 * @param corners cantos para o raio atual, para peças que têm um lado diferente do outro.
 */
@Composable
internal fun BaseButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    container: Color,
    contentColor: Color,
    contentPadding: PaddingValues,
    height: Dp = 48.dp,
    loading: Boolean = false,
    progress: Float? = null,
    accent: Color = container,
    border: BorderStroke? = null,
    shape: Shape? = null,
    corners: (Dp) -> Shape = ::m4Shape,
    content: @Composable () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val focused by interactions.collectIsFocusedAsState()
    val scale = animateFloatAsState(if (pressed) 0.97f else 1f, Material4Tokens.motion(), label = "m4_scale")
    val radius by animateDpAsState(if (pressed) height * 0.3f else height / 2, Material4Tokens.motion(), label = "m4_corner")
    val current = shape ?: corners(radius.coerceAtLeast(0.dp))
    val fade = if (enabled || loading) 1f else 0.4f

    Box(
        modifier = modifier
            .heightIn(min = height)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .then(
                if (loading) Modifier.progressBody(rememberProgressLook(progress, accent), current)
                else Modifier.background(container.copy(alpha = container.alpha * fade), current)
            )
            .then(
                when {
                    focused -> Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, current)
                    border != null -> Modifier.border(border, current)
                    else -> Modifier
                }
            )
            .clip(current)
            .clickable(interactions, ripple(), enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        val color = if (loading) MaterialTheme.colorScheme.onSurface else contentColor.copy(alpha = contentColor.alpha * fade)
        CompositionLocalProvider(LocalContentColor provides color) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge, content)
        }
    }
}

/** Fundo suave da cor [accent], para ações secundárias e itens escolhidos. */
internal fun ColorScheme.tonal(accent: Color): Color = accent.copy(alpha = 0.16f)

/** Vermelho mais claro que o de erro, para textos continuarem legíveis sobre as superfícies escuras. */
internal val ColorScheme.errorText: Color get() = lerp(error, Color.White, 0.3f)
