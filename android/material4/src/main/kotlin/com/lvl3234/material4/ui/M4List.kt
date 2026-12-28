package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

class M4ListRow(
    val title: String,
    val body: String? = null,
    val icon: (@Composable () -> Unit)? = null,
    val trailing: (@Composable () -> Unit)? = null,
    val onClick: () -> Unit
)

/** Lista em blocos separados que formam um só conjunto. O bloco tocado se destaca, arredondando os cantos. */
@Composable
fun M4SegmentedList(rows: List<M4ListRow>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { index, row ->
            Segment(row, first = index == 0, last = index == rows.lastIndex)
        }
    }
}

@Composable
private fun Segment(row: M4ListRow, first: Boolean, last: Boolean) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val top = corner(if (pressed || first) 28.dp else 6.dp)
    val bottom = corner(if (pressed || last) 28.dp else 6.dp)
    Surface(
        onClick = row.onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactions
    ) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            row.icon?.let { icon ->
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                    Box(
                        Modifier.size(40.dp).background(MaterialTheme.colorScheme.run { tonal(primary) }, m4Shape(14.dp)).padding(9.dp),
                        propagateMinConstraints = true
                    ) { icon() }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(row.title, style = MaterialTheme.typography.titleMedium)
                row.body?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            row.trailing?.invoke()
        }
    }
}

@Composable
private fun corner(target: Dp): Dp =
    // A mola passa um pouco do alvo, e canto negativo não existe.
    animateDpAsState(target, Material4Tokens.motion(), label = "m4_list_corner").value.coerceAtLeast(0.dp)
