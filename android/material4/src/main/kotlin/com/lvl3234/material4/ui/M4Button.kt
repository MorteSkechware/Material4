package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/** Primary começa cheio, Secondary enche ao tocar e Text não tem contorno. */
enum class M4ButtonStyle { Primary, Secondary, Text }

/**
 * Botão do Material 4. Com [loading], mostra o progresso por dentro e no contorno e ignora toques.
 *
 * @param destructive usa a cor de erro, para ações que não podem ser desfeitas.
 * @param progress de 0 a 1 durante [loading], ou null se a porcentagem não for conhecida.
 *   Com [destructive], o botão começa cheio e esvazia.
 */
@Composable
fun M4Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: M4ButtonStyle = M4ButtonStyle.Primary,
    destructive: Boolean = false,
    progress: Float? = null
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (destructive) colors.error else colors.primary
    val primary = style == M4ButtonStyle.Primary
    val plain = style == M4ButtonStyle.Text
    val loadingState = stringResource(R.string.m4_loading)

    LevelButton(
        onClick = onClick,
        modifier = modifier.semantics { if (loading) stateDescription = loadingState },
        enabled = enabled,
        loading = loading,
        progress = if (destructive) progress?.let { 1f - it } else progress,
        restLevel = if (primary) 1f else 0f,
        pressedLevel = if (primary) 0.72f else 1f,
        shape = m4HeadShape(top = 22.dp, bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
        body = if (plain) Color.Transparent else colors.surfaceContainerHigh,
        accent = accent,
        onAccent = if (destructive) colors.onError else colors.onPrimary,
        contentColor = accent,
        rim = when {
            plain -> Color.Transparent
            primary -> lerp(accent, Color.White, 0.6f)
            else -> accent.copy(alpha = 0.7f)
        }
    ) { Text(text, textAlign = TextAlign.Center) }
}
