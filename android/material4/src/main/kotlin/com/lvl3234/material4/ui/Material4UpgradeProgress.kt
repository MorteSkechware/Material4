package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * Não ocupa espaço quando [isUpgrading] é false.
 *
 * @param progress de 0 a 1, ou null enquanto a porcentagem ainda não é conhecida.
 */
@Composable
fun Material4UpgradeProgress(
    isUpgrading: Boolean,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    if (!isUpgrading) return

    val value = progress?.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .then(if (value != null) Modifier.progressSemantics(value) else Modifier.progressSemantics())
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .progressBody(value, m4HeadShape(top = 28.dp, bottom = 12.dp), MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (value != null) "${progressPercent(value)}%" else stringResource(R.string.m4_loading),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/**
 * Fundo que mostra [progress] por dentro e no contorno; null deixa um trecho girando no contorno.
 * O líquido é translúcido para que textos claros continuem legíveis por cima.
 */
@Composable
internal fun Modifier.progressBody(progress: Float?, shape: Shape, body: Color): Modifier {
    val colors = MaterialTheme.colorScheme
    val glow = LocalM4Glow.current
    val level by animateFloatAsState(progress ?: 0f, Material4Tokens.motion(), label = "m4_progress")
    val busy = if (progress == null) rememberBusy() else null
    val lit = remember(busy) { busy?.lit ?: Lit { progress(level, it) } }
    return neonBody(
        shape = shape,
        body = body,
        accent = colors.primary,
        rim = lerp(colors.primary, Color.White, 0.4f),
        rimWidth = 2.dp,
        track = colors.outline,
        fillAlpha = ProgressAlpha,
        lit = lit,
        halo = { if (glow) 1f else 0f },
        level = { busy?.level?.value ?: level }
    )
}
