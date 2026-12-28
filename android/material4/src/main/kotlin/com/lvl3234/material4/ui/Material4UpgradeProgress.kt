package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/**
 * Progresso do upgrade em uma peça que enche por dentro enquanto o contorno acende.
 * Com [isUninstalling], fica vermelha e faz o inverso: começa cheia e esvazia até 0%.
 * Não ocupa espaço quando nenhum dos dois está ativo.
 *
 * @param progress de 0 a 1, ou null enquanto a porcentagem ainda não é conhecida.
 */
@Composable
fun Material4UpgradeProgress(
    isUpgrading: Boolean,
    progress: Float?,
    modifier: Modifier = Modifier,
    isUninstalling: Boolean = false
) {
    if (!isUpgrading && !isUninstalling) return

    val value = shownLevel(progress, isUninstalling)
    Box(
        modifier = modifier
            .then(if (value != null) Modifier.progressSemantics(value) else Modifier.progressSemantics())
            .size(96.dp)
            .progressBody(rememberProgressLook(value, isUninstalling), m4Shape(32.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (value != null) "${progressPercent(value)}%" else stringResource(R.string.m4_loading),
            color = MaterialTheme.colorScheme.onSurface,
            style = if (value != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium
        )
    }
}

/** Quanto da peça fica cheio: na desinstalação, o que ainda falta remover. NaN conta como desconhecido. */
internal fun shownLevel(progress: Float?, isUninstalling: Boolean): Float? =
    progress?.takeUnless(Float::isNaN)?.coerceIn(0f, 1f)?.let { if (isUninstalling) 1f - it else it }

/** Aparência de um progresso em andamento: o nível já animado, o trecho aceso do contorno e a cor. */
internal class ProgressLook(val level: () -> Float, val lit: Lit, val accent: Color)

/** Com [isUninstalling], usa a cor de erro e, sem porcentagem, já começa cheio. */
@Composable
internal fun rememberProgressLook(level: Float?, isUninstalling: Boolean): ProgressLook =
    rememberProgressLook(level, with(MaterialTheme.colorScheme) { if (isUninstalling) error else primary }, isUninstalling)

/** [level] vem de [shownLevel]; null deixa um trecho girando no contorno. */
@Composable
internal fun rememberProgressLook(level: Float?, accent: Color, isUninstalling: Boolean = false): ProgressLook {
    // Sem porcentagem, já parte do lado certo: a desinstalação começa cheia.
    val shown = animateFloatAsState(level ?: if (isUninstalling) 1f else 0f, Material4Tokens.motion(), label = "m4_progress")
    val busy = if (level == null) rememberBusy() else null
    return remember(busy, accent) {
        ProgressLook(
            level = { busy?.level?.value ?: shown.value },
            lit = busy?.lit ?: Lit { progress(shown.value, it) },
            accent = accent
        )
    }
}

/**
 * Fundo que mostra [look] por dentro e no contorno.
 * O líquido é translúcido para que textos claros continuem legíveis por cima.
 */
@Composable
internal fun Modifier.progressBody(look: ProgressLook, shape: Shape): Modifier {
    val colors = MaterialTheme.colorScheme
    val glow = LocalM4Glow.current
    return neonBody(
        shape = shape,
        body = colors.surfaceContainerHigh,
        accent = look.accent,
        rim = lerp(look.accent, Color.White, 0.2f),
        rimWidth = 2.dp,
        track = colors.outline,
        fillAlpha = ProgressAlpha,
        lit = look.lit,
        halo = { if (glow) 1f else 0f },
        level = look.level
    )
}
