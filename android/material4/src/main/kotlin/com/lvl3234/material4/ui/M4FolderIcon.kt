package com.lvl3234.material4.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Pasta: mostra os quatro primeiros itens em miniatura, no mesmo recorte dos ícones de app.
 * Ocupa todo o espaço recebido, que deve ser quadrado.
 *
 * @param icon miniatura de cada item. Deve ocupar todo o espaço que recebe.
 */
@Composable
fun M4FolderIcon(count: Int, modifier: Modifier = Modifier, icon: @Composable (index: Int) -> Unit) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val gap = maxWidth * 0.08f
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f), m4Shape(maxWidth * 0.29f))
                .padding(maxWidth * 0.16f),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            for (row in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (index in row * 2..row * 2 + 1) {
                        if (index < count) {
                            Box(Modifier.weight(1f).aspectRatio(1f), propagateMinConstraints = true) { icon(index) }
                        } else {
                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }
        }
    }
}
