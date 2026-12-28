package com.lvl3234.material4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Controle rápido. Ligado, ganha a cor e cantos mais firmes; desligado, fica translúcido.
 *
 * @param body estado em palavras, como "Ligado".
 */
@Composable
fun M4Tile(
    label: String,
    body: String?,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val corner by animateDpAsState(if (active != pressed) 22.dp else 32.dp, Material4Tokens.motion(), label = "m4_tile_corner")
    val container by animateColorAsState(
        if (active) colors.primary else colors.surfaceContainerHigh.copy(alpha = 0.84f), Material4Tokens.effects(), label = "m4_tile_color"
    )
    Row(
        modifier
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { selected = active }
            .heightIn(min = 64.dp)
            .background(container, m4Shape(corner.coerceAtLeast(0.dp)))
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val color = if (active) colors.onPrimary else colors.onSurface
        CompositionLocalProvider(LocalContentColor provides color) {
            Box(Modifier.size(24.dp), propagateMinConstraints = true) { icon() }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                body?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Medidor de algo que enche, como bateria ou memória: por dentro e no contorno. [value] é o texto grande. */
@Composable
fun M4Gauge(progress: Float, value: String, label: String, modifier: Modifier = Modifier, warning: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val level = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    Column(
        modifier
            .progressBody(rememberProgressLook(level, if (warning) colors.error else colors.primary), m4Shape(28.dp))
            .semantics(mergeDescendants = true) { progressBarRangeInfo = ProgressBarRangeInfo(level, 0f..1f) }
            .heightIn(min = 104.dp)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = colors.onSurface, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurface, textAlign = TextAlign.Center, maxLines = 2)
    }
}
