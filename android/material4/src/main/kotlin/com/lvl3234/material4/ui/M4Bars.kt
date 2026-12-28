package com.lvl3234.material4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Barra de navegação no rodapé. O ícone da tela atual ganha a silhueta do robô, cheia e acesa. */
@Composable
fun M4NavigationBar(
    items: List<M4Item>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer, shape = m4HeadShape(28.dp, 0.dp)) {
        Row(Modifier.navigationBarsPadding().padding(8.dp).selectableGroup()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val width by animateDpAsState(if (selected) 60.dp else 40.dp, Material4Tokens.motion(), label = "m4_nav_width")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected, null, indication = null, role = Role.Tab) { onSelect(index) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BarIcon(selected, width, item)
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = with(MaterialTheme.colorScheme) { if (selected) onSurface else onSurfaceVariant },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Barra flutuante e translúcida de ferramentas. A ferramenta escolhida abre para mostrar o nome. */
@Composable
fun M4FloatingToolbar(
    items: List<M4Item>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
        shape = m4HeadShape(top = 28.dp, bottom = 14.dp)
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .selectable(selected, null, indication = null, role = Role.Tab) { onSelect(index) }
                        .semantics { contentDescription = item.label }
                        .widthIn(min = 48.dp)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BarIcon(selected, 40.dp, item)
                    AnimatedVisibility(
                        visible = selected,
                        enter = expandHorizontally(Material4Tokens.motion()) + fadeIn(Material4Tokens.effects()),
                        exit = shrinkHorizontally(Material4Tokens.motion()) + fadeOut(Material4Tokens.effects())
                    ) {
                        Text(item.label, Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun BarIcon(selected: Boolean, width: Dp, item: M4Item) {
    val colors = MaterialTheme.colorScheme
    val glow = LocalM4Glow.current
    val level = animateFloatAsState(if (selected) 1f else 0f, Material4Tokens.motion(), label = "m4_bar_level")
    val tint by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSurfaceVariant, Material4Tokens.effects(), label = "m4_bar_tint"
    )
    Box(
        modifier = Modifier
            .size(width, 34.dp)
            .neonBody(
                shape = m4HeadShape(top = 17.dp, bottom = 8.dp),
                body = Color.Transparent,
                accent = colors.primary,
                rim = if (selected) lerp(colors.primary, Color.White, 0.6f) else Color.Transparent,
                halo = { if (glow) level.value.coerceIn(0f, 1f) else 0f },
                level = { level.value }
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            Box(Modifier.size(22.dp), propagateMinConstraints = true) { item.icon() }
        }
    }
}
