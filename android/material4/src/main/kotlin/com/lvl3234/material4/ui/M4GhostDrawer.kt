package com.lvl3234.material4.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/**
 * Ghost Drawer do Material 4:
 * painel lateral inicialmente invisível, acionado por um botão/estado
 * e fechado automaticamente ao tocar fora dele (ou no botão voltar).
 */
@Composable
fun M4GhostDrawer(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    fromEnd: Boolean = false,
    width: Dp = 280.dp,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
    scrimColor: Color = Color.Black.copy(alpha = 0.45f),
    animationDurationMillis: Int = 220,
    content: @Composable ColumnScope.() -> Unit
) {
    if (visible) {
        BackHandler(onBack = onDismissRequest)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim clicável para fechar ao tocar fora
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(animationDurationMillis)),
            exit = fadeOut(animationSpec = tween(animationDurationMillis))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = stringResource(R.string.m4_drawer_close),
                        onClick = onDismissRequest
                    )
            )
        }

        // Painel lateral fantasma
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = if (fromEnd) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            M4Drawer(
                visible = visible,
                fromEnd = fromEnd,
                width = width,
                cornerRadius = cornerRadius,
                containerColor = containerColor,
                contentColor = contentColor,
                borderColor = borderColor,
                animationDurationMillis = animationDurationMillis,
                content = content
            )
        }
    }
}
