package com.lvl3234.material4.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/** Item com ícone de barras e menus. */
class M4Item(val label: String, val icon: @Composable () -> Unit)

/**
 * Botão flutuante em flor. Ao tocar, vira círculo, o "+" gira até virar "×" e os [items] sobem um após o outro.
 * Voltar também fecha.
 */
@Composable
fun M4FabMenu(
    label: String,
    items: List<M4Item>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val glow = LocalM4Glow.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val morph = animateFloatAsState(if (expanded || pressed) 1f else 0f, Material4Tokens.motion(), label = "m4_fab_morph")
    val state = stringResource(if (expanded) R.string.m4_expanded else R.string.m4_collapsed)

    BackHandler(expanded) { expanded = false }

    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { index, item ->
            // Quanto mais longe do botão, mais lenta a mola: os itens chegam em sequência.
            val distance = items.lastIndex - index
            val stiffness = Spring.StiffnessMedium / (1f + distance)
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(spring(1f, stiffness)) +
                    scaleIn(spring(Material4Tokens.RotaryDamping, stiffness), 0.4f, TransformOrigin(1f, 1f)),
                exit = fadeOut(Material4Tokens.effects()) + scaleOut(Material4Tokens.effects(), 0.6f, TransformOrigin(1f, 1f))
            ) {
                Surface(
                    onClick = { expanded = false; onSelect(index) },
                    shape = m4HeadShape(top = 22.dp, bottom = 10.dp),
                    color = colors.surfaceContainerHigh,
                    contentColor = colors.onSurface
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 52.dp).padding(start = 16.dp, end = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalContentColor provides colors.primary) {
                            Box(Modifier.size(24.dp), propagateMinConstraints = true) { item.icon() }
                        }
                        Text(item.label, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .semantics { contentDescription = label; stateDescription = state }
                .clickable(interactions, indication = null, role = Role.Button) { expanded = !expanded }
                .size(68.dp)
                .morphBody(
                    from = M4MorphShape.Flower,
                    to = M4MorphShape.Circle,
                    body = colors.surfaceContainerHigh,
                    accent = colors.primary,
                    rim = lerp(colors.primary, Color.White, 0.6f),
                    morph = { morph.value },
                    halo = { if (glow) 1f else 0f },
                    level = { 1f }
                ),
            contentAlignment = Alignment.Center
        ) {
            val turn = animateFloatAsState(if (expanded) 135f else 0f, Material4Tokens.motion(), label = "m4_fab_turn")
            Icon(
                painterResource(R.drawable.m4_ic_add), null,
                Modifier.size(28.dp).graphicsLayer { rotationZ = turn.value }, tint = colors.onPrimary
            )
        }
    }
}
