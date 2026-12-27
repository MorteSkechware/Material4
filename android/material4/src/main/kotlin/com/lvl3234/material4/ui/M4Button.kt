package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

enum class M4ButtonStyle { Primary, Secondary, Text }

/** Botão do Material 4. Com [loading], mantém a largura, mostra um indicador e ignora toques. */
@Composable
fun M4Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: M4ButtonStyle = M4ButtonStyle.Primary
) {
    val canClick = enabled && !loading
    val shape = RoundedCornerShape(14.dp)
    val padding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    val loadingState = stringResource(R.string.m4_loading)
    val buttonModifier = modifier
        .heightIn(min = 48.dp)
        .semantics {
            if (loading) {
                contentDescription = text
                stateDescription = loadingState
            }
        }
    val content: @Composable RowScope.() -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            // O texto invisível reserva o espaço, para o botão não encolher ao carregar.
            Text(text, Modifier.alpha(if (loading) 0f else 1f))
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        }
    }

    when (style) {
        M4ButtonStyle.Primary ->
            Button(onClick, buttonModifier, canClick, shape, contentPadding = padding, content = content)
        M4ButtonStyle.Secondary ->
            OutlinedButton(onClick, buttonModifier, canClick, shape, contentPadding = padding, content = content)
        M4ButtonStyle.Text ->
            TextButton(onClick, buttonModifier, canClick, shape, contentPadding = padding, content = content)
    }
}
