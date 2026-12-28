package com.lvl3234.material4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Chave liga/desliga. O círculo cresce ao ligar.
 *
 * @param onCheckedChange null quando a linha inteira em volta já trata o toque.
 */
@Composable
fun M4Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val position = animateFloatAsState(if (checked) 1f else 0f, Material4Tokens.motion(), label = "m4_switch")
    val track by animateColorAsState(if (checked) colors.primary else colors.outline, Material4Tokens.effects(), label = "m4_switch_track")
    val thumb by animateColorAsState(
        if (checked) colors.onPrimary else colors.onSurfaceVariant, Material4Tokens.effects(), label = "m4_switch_thumb"
    )
    val touch = if (onCheckedChange == null) {
        Modifier
    } else {
        Modifier
            .minimumInteractiveComponentSize()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    }

    Spacer(
        modifier
            .then(touch)
            .alpha(if (enabled) 1f else 0.4f)
            .size(52.dp, 32.dp)
            .background(track, M4Pill)
            .drawBehind {
                val radius = (8.dp + 4.dp * position.value).toPx()
                val inset = size.height / 2f
                val along = if (layoutDirection == LayoutDirection.Ltr) position.value else 1f - position.value
                val center = Offset(inset + (size.width - inset * 2) * along, inset)
                drawCircle(thumb, radius, center)
            }
    )
}
