package com.lvl3234.material4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Barra de navegação flutuante, solta do rodapé. A tela atual ganha uma pílula suave atrás do ícone. */
@Composable
fun M4NavigationBar(
    items: List<M4Item>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
        color = colors.surfaceContainerHigh,
        shape = m4Shape(32.dp)
    ) {
        Row(Modifier.padding(6.dp).selectableGroup()) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val width by animateDpAsState(if (selected) 60.dp else 32.dp, Material4Tokens.motion(), label = "m4_nav_width")
                val pill by animateColorAsState(
                    if (selected) colors.tonal(colors.primary) else Color.Transparent, Material4Tokens.effects(), label = "m4_nav_pill"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected, null, indication = null, role = Role.Tab) { onSelect(index) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.size(width, 32.dp).background(pill, M4Pill), contentAlignment = Alignment.Center) {
                        BarIcon(item, if (selected) colors.primary else colors.onSurfaceVariant)
                    }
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

/** Barra flutuante e translúcida de ferramentas. A ferramenta escolhida vira uma pílula com o nome. */
@Composable
fun M4FloatingToolbar(
    items: List<M4Item>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier, color = colors.surfaceContainerHigh.copy(alpha = 0.84f), shape = M4Pill) {
        Row(Modifier.padding(6.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val pill by animateColorAsState(
                    if (selected) colors.primary else Color.Transparent, Material4Tokens.effects(), label = "m4_tool_pill"
                )
                val content = if (selected) colors.onPrimary else colors.onSurfaceVariant
                Row(
                    modifier = Modifier
                        .selectable(selected, null, indication = null, role = Role.Tab) { onSelect(index) }
                        .semantics { contentDescription = item.label }
                        .widthIn(min = 48.dp)
                        .heightIn(min = 48.dp)
                        .background(pill, M4Pill)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BarIcon(item, content)
                    AnimatedVisibility(
                        visible = selected,
                        enter = expandHorizontally(Material4Tokens.motion()) + fadeIn(Material4Tokens.effects()),
                        exit = shrinkHorizontally(Material4Tokens.motion()) + fadeOut(Material4Tokens.effects())
                    ) {
                        Text(
                            item.label, Modifier.padding(start = 8.dp, end = 4.dp),
                            color = content, style = MaterialTheme.typography.labelLarge, maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BarIcon(item: M4Item, color: Color) {
    val tint by animateColorAsState(color, Material4Tokens.effects(), label = "m4_bar_tint")
    CompositionLocalProvider(LocalContentColor provides tint) {
        Box(Modifier.size(24.dp), propagateMinConstraints = true) { item.icon() }
    }
}
