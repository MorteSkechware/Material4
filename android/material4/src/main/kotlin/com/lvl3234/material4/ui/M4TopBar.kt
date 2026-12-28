package com.lvl3234.material4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/**
 * Barra do topo. O título começa grande, em uma linha só dele, e sobe para o lado do botão quando [collapsed].
 *
 * @param onBack null quando não há para onde voltar.
 */
@Composable
fun M4TopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    collapsed: Boolean = false,
    actions: @Composable () -> Unit = {}
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            Modifier.heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                M4IconButton(stringResource(R.string.m4_back), onBack) { Icon(painterResource(R.drawable.m4_ic_back), null) }
            }
            Box(Modifier.weight(1f)) { SmallTitle(title, collapsed) }
            actions()
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = fadeIn(Material4Tokens.effects()) + expandVertically(Material4Tokens.effects()),
            exit = fadeOut(Material4Tokens.effects()) + shrinkVertically(Material4Tokens.effects())
        ) {
            Title(title, MaterialTheme.typography.headlineLarge, Modifier.padding(start = 8.dp, top = 16.dp, bottom = 8.dp), lines = 2)
        }
    }
}

@Composable
private fun SmallTitle(title: String, visible: Boolean) =
    AnimatedVisibility(visible, enter = fadeIn(Material4Tokens.effects()), exit = fadeOut(Material4Tokens.effects())) {
        Title(title, MaterialTheme.typography.titleLarge)
    }

@Composable
private fun Title(text: String, style: TextStyle, modifier: Modifier = Modifier, lines: Int = 1) =
    Text(text, modifier.semantics { heading() }, style = style, maxLines = lines, overflow = TextOverflow.Ellipsis)
