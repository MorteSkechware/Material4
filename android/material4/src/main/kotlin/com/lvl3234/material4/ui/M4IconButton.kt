package com.lvl3234.material4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Botão só com ícone. O círculo ganha cantos ao tocar; com [checked], fica assim e com a cor cheia enquanto ligado.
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
    val radius by animateDpAsState(if (pressed != on) size * 0.3f else size / 2, Material4Tokens.motion(), label = "m4_icon_corner")
    val container by animateColorAsState(
        if (on) colors.primary else colors.surfaceContainerHigh, Material4Tokens.effects(), label = "m4_icon_container"
    )
    val content by animateColorAsState(if (on) colors.onPrimary else colors.onSurface, Material4Tokens.effects(), label = "m4_icon_color")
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
            .background(container.copy(alpha = container.alpha * fade), m4Shape(radius.coerceAtLeast(0.dp)))
            .padding(size * 0.25f),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        CompositionLocalProvider(LocalContentColor provides content.copy(alpha = fade), content = icon)
    }
}
