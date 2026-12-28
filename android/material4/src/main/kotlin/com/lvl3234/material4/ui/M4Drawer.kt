package com.lvl3234.material4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Drawer do Material 4:
 * painel lateral que abre e fecha com animação leve e largura personalizável.
 */
@Composable
fun M4Drawer(
    visible: Boolean,
    modifier: Modifier = Modifier,
    fromEnd: Boolean = false,
    width: Dp = 280.dp,
    cornerRadius: Dp = 32.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    borderColor: Color = Color.Transparent,
    tonalElevation: Dp = 4.dp,
    animationDurationMillis: Int = 240,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = if (fromEnd) {
        RoundedCornerShape(topStart = cornerRadius, bottomStart = cornerRadius)
    } else {
        RoundedCornerShape(topEnd = cornerRadius, bottomEnd = cornerRadius)
    }

    // Os deslocamentos são físicos, então o lado se inverte em idiomas da direita para a esquerda.
    val fromRight = fromEnd == (LocalLayoutDirection.current == LayoutDirection.Ltr)

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInHorizontally(
            animationSpec = tween(animationDurationMillis, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> if (fromRight) fullWidth else -fullWidth }
        ) + fadeIn(animationSpec = tween(animationDurationMillis)),
        exit = slideOutHorizontally(
            animationSpec = tween(animationDurationMillis, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> if (fromRight) fullWidth else -fullWidth }
        ) + fadeOut(animationSpec = tween(animationDurationMillis))
    ) {
        Surface(
            modifier = Modifier
                .width(width)
                .fillMaxHeight(),
            shape = shape,
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = tonalElevation,
            border = if (borderColor.alpha > 0f) BorderStroke(1.dp, borderColor) else null
        ) {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                    .padding(16.dp),
                content = content
            )
        }
    }
}
