package com.lvl3234.material4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Abas. A pílula estica até a aba tocada antes de soltar a anterior. */
@Composable
fun M4Tabs(tabs: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // A borda da frente corre mais que a de trás, então a pílula se estica no caminho.
    var last by remember { mutableIntStateOf(selectedIndex) }
    var forward by remember { mutableStateOf(true) }
    if (last != selectedIndex) {
        forward = selectedIndex > last
        last = selectedIndex
    }
    val fast = spring<Float>(Material4Tokens.RotaryDamping, Spring.StiffnessMedium)
    val slow = spring<Float>(Material4Tokens.RotaryDamping, Spring.StiffnessLow)
    val start = animateFloatAsState(selectedIndex.toFloat(), if (forward) slow else fast, label = "m4_tab_start")
    val end = animateFloatAsState(selectedIndex + 1f, if (forward) fast else slow, label = "m4_tab_end")
    val pill = remember { m4Shape(20.dp) }

    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer, m4Shape(26.dp))
            .padding(6.dp)
            .drawBehind {
                val cell = size.width / tabs.size
                val from = start.value.coerceIn(0f, tabs.size.toFloat()) * cell
                val to = end.value.coerceIn(0f, tabs.size.toFloat()) * cell
                val left = if (layoutDirection == LayoutDirection.Ltr) from else size.width - to
                val outline = pill.createOutline(Size((to - from).coerceAtLeast(0f), size.height), layoutDirection, this)
                translate(left) { drawOutline(outline, colors.primary) }
            }
            .selectableGroup()
    ) {
        tabs.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            val text by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, Material4Tokens.effects(), label = "m4_tab_text")
            Box(
                Modifier
                    .weight(1f)
                    .selectable(selected, null, indication = null, role = Role.Tab) { onSelect(index) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) { Text(tab, color = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** Barra lateral, para telas largas ou deitadas. Mesmo papel da [M4NavigationBar]. */
@Composable
fun M4SideRail(items: List<M4Item>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier.width(88.dp), shape = m4Shape(32.dp), color = colors.surfaceContainerHigh) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 6.dp).selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val height by animateDpAsState(if (selected) 44.dp else 32.dp, Material4Tokens.motion(), label = "m4_rail_height")
                Column(
                    Modifier.fillMaxWidth().selectable(selected, null, indication = null, role = Role.Tab) { onSelect(index) }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        Modifier.size(60.dp, height).background(if (selected) colors.tonal(colors.primary) else Color.Transparent, M4Pill),
                        contentAlignment = Alignment.Center
                    ) { BarIcon(item, if (selected) colors.primary else colors.onSurfaceVariant) }
                    Text(
                        item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
