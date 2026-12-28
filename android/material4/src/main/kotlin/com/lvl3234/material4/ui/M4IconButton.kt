package com.lvl3234.material4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Botão só com ícone. O círculo vira flor ao tocar; com [checked], também enche e fica em flor enquanto ligado.
 *
 * @param label lido pelo leitor de tela.
 * @param checked null para um botão comum, ou o estado de um botão liga/desliga.
 */
@Composable
fun M4IconButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    checked: Boolean? = null,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    icon: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val on = checked == true
    val glow = LocalM4Glow.current
    val morph = animateFloatAsState(if (pressed != on) 1f else 0f, Material4Tokens.motion(), label = "m4_icon_morph")
    val level = animateFloatAsState(if (on) 1f else 0f, Material4Tokens.motion(), label = "m4_icon_level")
    val content by animateColorAsState(if (on) colors.onPrimary else colors.primary, Material4Tokens.effects(), label = "m4_icon_color")
    val fade = if (enabled) 1f else 0.4f
    val touch = if (checked == null) {
        Modifier.clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(checked, interactions, indication = null, enabled = enabled, role = Role.Switch) { onClick() }
    }

    Box(
        modifier = modifier
            .semantics { contentDescription = label }
            .then(touch)
            .size(size)
            .morphBody(
                from = M4MorphShape.Circle,
                to = M4MorphShape.Flower,
                body = colors.surfaceContainerHigh,
                accent = colors.primary.copy(alpha = fade),
                rim = if (on) lerp(colors.primary, Color.White, 0.6f).copy(alpha = fade) else colors.outline,
                morph = { morph.value },
                halo = { if (glow && enabled) level.value.coerceIn(0f, 1f) else 0f },
                level = { level.value }
            )
            .padding(size * 0.25f),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        CompositionLocalProvider(LocalContentColor provides content.copy(alpha = fade), content = icon)
    }
}
