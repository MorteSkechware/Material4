package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lvl3234.material4.R
import com.lvl3234.material4.state.DeviceTierConfig
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val HeadFill = Color(0xFF1A1E24)
private val IdleOutline = Color(0xFF3E4652)

/**
 * Progresso de 0 a 1 em uma cabeça de robô Android que enche de baixo para cima.
 * O contorno acende junto, subindo pelos dois lados. Verde indica progresso e vermelho, com [isError],
 * indica alerta ou erro. Com [isUninstalling], fica vermelho e faz o inverso: começa cheio e esvazia até 0%.
 *
 * No perfil reduzido o desenho não tem brilho nem raios. O tamanho [size] é a largura,
 * já com a folga para o brilho.
 */
@Composable
fun AndroidHeadProgress(
    progress: Float,
    tierConfig: DeviceTierConfig,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    size: Dp = 140.dp,
    isUninstalling: Boolean = false
) {
    val target = shownLevel(if (progress.isNaN()) 0f else progress, isUninstalling) ?: 0f
    val percent = progressPercent(target)
    val level by animateFloatAsState(target, Material4Tokens.motion(), label = "m4_android_head")
    val red = isError || isUninstalling
    val accent = if (red) Material4Tokens.Error else Material4Tokens.Primary
    val complete = target >= 1f && !isUninstalling
    val glow = tierConfig.enableBlur
    val description = stringResource(
        when {
            isError -> R.string.m4_progress_error
            isUninstalling -> R.string.m4_progress_uninstall
            else -> R.string.m4_progress
        },
        percent
    )

    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(
            Modifier
                .size(size, size * 0.8f)
                .drawWithCache {
                    val shape = headShape(this.size.width)
                    val liquid = Path()
                    val segment = Path()
                    onDrawBehind { drawHead(shape, level, accent, glow, rays = glow && complete, liquid, segment) }
                }
        )
        Text(
            text = "$percent%",
            color = if (complete || red) accent else MaterialTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Arredonda para baixo, para que 100% só apareça quando terminar. */
internal fun progressPercent(progress: Float): Int = (progress * 100f + 0.001f).toInt()

private class HeadShape(
    val outline: Path,
    val contour: Contour,
    val fill: Path,
    val top: Float,
    val bottom: Float,
    val eyes: List<Offset>,
    val eyeRadius: Float,
    val stroke: Float,
    val rays: List<Pair<Offset, Offset>>
)

private fun headShape(width: Float): HeadShape {
    val head = width * 0.64f
    val left = (width - head) / 2f
    val top = width * 0.34f
    val bottom = top + head * 0.59f

    val body = Path().apply { addHead(Rect(left, top, left + head, bottom), corner = head * 0.07f) }
    val outline = listOf(0.19f to 0.28f, 0.81f to 0.72f).fold(body) { path, (tipX, baseX) ->
        val antenna = capsule(
            from = Offset(left + head * baseX, top + head * 0.09f),
            to = Offset(left + head * tipX, top - head * 0.077f),
            radius = head * 0.043f
        )
        Path().apply { op(path, antenna, PathOperation.Union) }
    }

    val inset = head * 0.035f
    val inner = Rect(left + inset, top + inset, left + head - inset, bottom - inset)
    val center = Offset(width / 2f, top + head * 0.36f)
    val rays = (-210..30 step 20).map { degrees ->
        val direction = Offset(cos(degrees * PI / 180).toFloat(), sin(degrees * PI / 180).toFloat())
        val outer = if (degrees in -130..-50) 0.55f else 0.48f
        center + direction * (width * 0.4f) to center + direction * (width * outer)
    }
    return HeadShape(
        outline = outline,
        contour = Contour(outline),
        fill = Path().apply { addHead(inner, corner = head * 0.045f) },
        top = inner.top,
        bottom = inner.bottom,
        eyes = listOf(0.275f, 0.725f).map { Offset(left + head * it, top + head * 0.316f) },
        eyeRadius = head * 0.056f,
        stroke = head * 0.022f,
        rays = rays
    )
}

/** Meia elipse sobre uma base de cantos arredondados. */
private fun Path.addHead(bounds: Rect, corner: Float) {
    val domeHeight = bounds.height * 0.74f
    val c = corner * 2
    moveTo(bounds.left, bounds.bottom - corner)
    arcTo(Rect(bounds.left, bounds.top, bounds.right, bounds.top + domeHeight * 2), 180f, 180f, false)
    lineTo(bounds.right, bounds.bottom - corner)
    arcTo(Rect(bounds.right - c, bounds.bottom - c, bounds.right, bounds.bottom), 0f, 90f, false)
    lineTo(bounds.left + corner, bounds.bottom)
    arcTo(Rect(bounds.left, bounds.bottom - c, bounds.left + c, bounds.bottom), 90f, 90f, false)
    close()
}

private fun capsule(from: Offset, to: Offset, radius: Float) = Path().apply {
    val angle = atan2(to.y - from.y, to.x - from.x) * 180f / PI.toFloat()
    arcTo(Rect(from, radius), angle + 90f, 180f, true)
    arcTo(Rect(to, radius), angle - 90f, 180f, false)
    close()
}

private fun DrawScope.drawHead(
    shape: HeadShape,
    level: Float,
    accent: Color,
    glow: Boolean,
    rays: Boolean,
    liquid: Path,
    segment: Path
) {
    if (rays) {
        shape.rays.forEach { (start, end) ->
            val fade = Brush.linearGradient(listOf(accent, accent.copy(alpha = 0f)), start, end)
            drawLine(fade, start, end, strokeWidth = shape.stroke, cap = StrokeCap.Round)
        }
    }
    // A mola pode passar um pouco de 1 antes de assentar.
    val filled = level.coerceIn(0f, 1f)
    val lit = shape.contour.progress(filled, segment)
    if (glow) drawHalo(lit, accent, shape.stroke, strength = 1f)

    drawPath(shape.outline, HeadFill)
    clipPath(shape.fill) {
        val area = Size(size.width, shape.bottom)
        drawPath(liquid.setLiquid(area, filled, shape.stroke * 1.6f, top = shape.top), accent)
    }

    drawPath(shape.outline, IdleOutline, style = neon(shape.stroke))
    drawPath(lit, if (glow) lerp(accent, Color.White, 0.6f) else accent, style = neon(shape.stroke))
    shape.eyes.forEach {
        drawCircle(Material4Tokens.Surface, shape.eyeRadius, it)
        drawCircle(IdleOutline, shape.eyeRadius, it, style = Stroke(shape.stroke / 2f))
    }
}

private fun neon(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
