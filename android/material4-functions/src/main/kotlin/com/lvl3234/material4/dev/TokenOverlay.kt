package com.lvl3234.material4.dev

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.m4HeadShape

/** Painel com as cores do tema por cima da tela. Aparece só com o modo dev e a opção do inspetor ligados. */
@Composable
fun TokenOverlay(modifier: Modifier = Modifier) {
    val enabled by DevModeController.isEnabled.collectAsState()
    val visible by DevModeController.tokenOverlay.collectAsState()
    if (!enabled || !visible) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = m4HeadShape(top = 28.dp, bottom = 12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        FlowRow(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            maxItemsInEachRow = 2
        ) {
            Material4Tokens.Colors.forEach { (name, color) -> Swatch(name, color, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Swatch(name: String, color: Color, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = m4HeadShape(top = 12.dp, bottom = 5.dp),
            color = color,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant)
        ) { Spacer(Modifier.size(24.dp)) }
        Column {
            Text(name, style = MaterialTheme.typography.labelMedium)
            Text(
                "#%06X".format(color.toArgb() and 0xFFFFFF),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
