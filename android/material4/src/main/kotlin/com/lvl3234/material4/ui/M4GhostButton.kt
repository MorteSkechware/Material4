package com.lvl3234.material4.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Botão transparente, com contorno discreto opcional. Ao tocar, um nível baixo acende na base. */
@Composable
fun M4GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showBorder: Boolean = true,
    borderWidth: Dp = 1.dp,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = m4HeadShape(top = 22.dp, bottom = 8.dp)
) {
    LevelButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = false,
        progress = null,
        restLevel = 0f,
        pressedLevel = 0.12f,
        shape = shape,
        contentPadding = contentPadding,
        body = Color.Transparent,
        accent = contentColor,
        onAccent = contentColor,
        contentColor = contentColor,
        rim = if (showBorder) borderColor else Color.Transparent,
        rimWidth = borderWidth
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon?.invoke()
            Text(text)
            trailingIcon?.invoke()
        }
    }
}
