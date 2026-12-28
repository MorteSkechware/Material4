package com.lvl3234.material4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Escolha única entre poucas opções. A escolhida ganha cor, fica mais larga e empurra as vizinhas, assim como a que é tocada. */
@Composable
fun M4ButtonGroup(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { index, option ->
            val interactions = remember { MutableInteractionSource() }
            val pressed by interactions.collectIsPressedAsState()
            val selected = index == selectedIndex
            val share by animateFloatAsState(
                1f + (if (selected) 0.25f else 0f) + (if (pressed) 0.15f else 0f), Material4Tokens.motion(), label = "m4_group_width"
            )
            val corner by animateDpAsState(if (selected) 24.dp else 12.dp, Material4Tokens.motion(), label = "m4_group_corner")
            val color by animateColorAsState(
                if (selected) colors.primary else colors.surfaceContainerHigh, Material4Tokens.effects(), label = "m4_group_color"
            )
            val text by animateColorAsState(
                if (selected) colors.onPrimary else colors.onSurface, Material4Tokens.effects(), label = "m4_group_text"
            )
            Box(
                modifier = Modifier
                    .weight(share)
                    .heightIn(min = 48.dp)
                    .background(color, m4Shape(corner.coerceAtLeast(0.dp)))
                    .selectable(selected, interactions, indication = null, role = Role.RadioButton) { onSelect(index) }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(option, color = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
