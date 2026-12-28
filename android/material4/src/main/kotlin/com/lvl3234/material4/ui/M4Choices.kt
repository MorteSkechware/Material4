package com.lvl3234.material4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/** Filtros que se ligam e desligam. O ligado ganha a cor, um "✓" e cantos mais firmes. */
@Composable
fun M4FilterChips(options: List<String>, selected: Set<Int>, onToggle: (Int) -> Unit, modifier: Modifier = Modifier) {
    Chips(options, modifier) { index, interactions ->
        Modifier.toggleable(index in selected, interactions, indication = null, role = Role.Checkbox) { onToggle(index) } to (index in selected)
    }
}

/** Uma escolha entre várias. Para até quatro opções curtas, [M4ButtonGroup] ocupa melhor a linha. */
@Composable
fun M4ChoiceChips(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Chips(options, modifier.selectableGroup()) { index, interactions ->
        Modifier.selectable(index == selectedIndex, interactions, indication = null, role = Role.RadioButton) { onSelect(index) } to
            (index == selectedIndex)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(options: List<String>, modifier: Modifier, touch: (Int, MutableInteractionSource) -> Pair<Modifier, Boolean>) {
    val colors = MaterialTheme.colorScheme
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, option ->
            val interactions = remember { MutableInteractionSource() }
            val pressed by interactions.collectIsPressedAsState()
            val (chip, on) = touch(index, interactions)
            val corner by animateDpAsState(if (on || pressed) 14.dp else 24.dp, Material4Tokens.motion(), label = "m4_chip_corner")
            val color by animateColorAsState(
                if (on) colors.primary else colors.surfaceContainerHigh, Material4Tokens.effects(), label = "m4_chip_color"
            )
            val text = if (on) colors.onPrimary else colors.onSurface
            Row(
                chip.heightIn(min = 48.dp).background(color, m4Shape(corner.coerceAtLeast(0.dp))).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    on,
                    enter = expandHorizontally(Material4Tokens.motion()) + fadeIn(Material4Tokens.effects()),
                    exit = shrinkHorizontally(Material4Tokens.motion()) + fadeOut(Material4Tokens.effects())
                ) {
                    Icon(painterResource(R.drawable.m4_ic_check), null, Modifier.padding(end = 8.dp).size(18.dp), tint = text)
                }
                Text(option, color = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

/** Amostras de cor. A escolhida cresce e ganha um "✓". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun M4ColorChoice(
    colors: List<Pair<String, Color>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEachIndexed { index, (name, color) ->
            val on = index == selectedIndex
            val size by animateDpAsState(if (on) 52.dp else 40.dp, Material4Tokens.motion(), label = "m4_color_size")
            Box(
                Modifier
                    .size(56.dp)
                    .selectable(on, null, indication = null, role = Role.RadioButton) { onSelect(index) }
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(size).background(color, m4Shape(size * 0.36f)), contentAlignment = Alignment.Center) {
                    if (on) Icon(painterResource(R.drawable.m4_ic_check), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}
