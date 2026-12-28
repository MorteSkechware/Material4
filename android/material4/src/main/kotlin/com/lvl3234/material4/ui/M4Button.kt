package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/** Primary tem a cor cheia, Secondary um tom suave dela e Text não tem fundo. */
enum class M4ButtonStyle { Primary, Secondary, Text }

enum class M4ButtonSize(internal val height: Dp, internal val side: Dp) {
    Medium(48.dp, 24.dp),
    Large(60.dp, 32.dp),
    ExtraLarge(84.dp, 44.dp)
}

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
    progress: Float? = null,
    size: M4ButtonSize = M4ButtonSize.Medium
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (destructive) colors.error else colors.primary
    val label = if (destructive) colors.errorText else accent
    val loadingState = stringResource(R.string.m4_loading)

    BaseButton(
        onClick = onClick,
        modifier = modifier.semantics { if (loading) stateDescription = loadingState },
        enabled = enabled,
        container = when (style) {
            M4ButtonStyle.Primary -> accent
            M4ButtonStyle.Secondary -> colors.tonal(accent)
            M4ButtonStyle.Text -> Color.Transparent
        },
        contentColor = when {
            style != M4ButtonStyle.Primary -> label
            destructive -> colors.onError
            else -> colors.onPrimary
        },
        contentPadding = PaddingValues(horizontal = if (style == M4ButtonStyle.Text) 16.dp else size.side, vertical = 12.dp),
        height = size.height,
        loading = loading,
        progress = shownLevel(progress, isUninstalling = destructive),
        accent = accent
    ) {
        val textStyle = with(MaterialTheme.typography) {
            when (size) {
                M4ButtonSize.Medium -> labelLarge
                M4ButtonSize.Large -> titleMedium
                M4ButtonSize.ExtraLarge -> titleLarge
            }
        }
        Text(text, textAlign = TextAlign.Center, style = textStyle)
    }
}
