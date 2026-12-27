package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Chave liga/desliga: enche por baixo ao ligar, e o botão que desliza é o olho do robô.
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
    val glow = LocalM4Glow.current
    val position = animateFloatAsState(if (checked) 1f else 0f, Material4Tokens.motion(), label = "m4_switch")
    val rim = if (checked) lerp(colors.primary, Color.White, 0.6f) else colors.onSurfaceVariant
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
            .size(56.dp, 32.dp)
            .neonBody(
                shape = m4HeadShape(top = 16.dp, bottom = 9.dp),
                body = colors.surfaceContainerHigh,
                accent = colors.primary,
                rim = rim,
                halo = { if (glow && enabled) position.value.coerceIn(0f, 1f) else 0f },
                level = { position.value }
            )
            .drawBehind {
                val radius = 9.dp.toPx()
                val inset = size.height / 2f
                val along = if (layoutDirection == LayoutDirection.Ltr) position.value else 1f - position.value
                val center = Offset(inset + (size.width - inset * 2) * along, inset)
                drawCircle(colors.surface, radius, center)
                drawCircle(rim, radius, center, style = Stroke(1.5.dp.toPx()))
            }
    )
}
