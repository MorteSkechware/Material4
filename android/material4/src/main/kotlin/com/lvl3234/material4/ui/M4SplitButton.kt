package com.lvl3234.material4.ui

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R

/** Ação principal com um botão ao lado que abre as [actions] em um cartão. A seta gira enquanto ele está aberto. */
@Composable
fun M4SplitButton(
    text: String,
    onClick: () -> Unit,
    actions: List<M4IconAction>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val open = remember { MutableTransitionState(false) }
    val turn = animateFloatAsState(if (open.targetState) 180f else 0f, Material4Tokens.motion(), label = "m4_split_turn")
    val more = stringResource(R.string.m4_more_options)

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Part(onClick, enabled, { RoundedCornerShape(topStart = it, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = it) }, 24, Modifier.weight(1f, fill = false)) {
            Text(text)
        }
        Box {
            Part(
                { open.targetState = !open.targetState }, enabled,
                { RoundedCornerShape(topStart = 8.dp, topEnd = it, bottomEnd = it, bottomStart = 8.dp) }, 14,
                Modifier.semantics { contentDescription = more }
            ) {
                Icon(painterResource(R.drawable.m4_ic_expand), null, Modifier.graphicsLayer { rotationZ = turn.value })
            }
            AnchoredCard(open, label = text) {
                ActionRows(actions) { open.targetState = false }
            }
        }
    }
}

@Composable
private fun Part(
    onClick: () -> Unit,
    enabled: Boolean,
    corners: (Dp) -> Shape,
    sidePadding: Int,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    BaseButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        container = colors.primary,
        contentColor = colors.onPrimary,
        contentPadding = PaddingValues(horizontal = sidePadding.dp, vertical = 12.dp),
        corners = corners,
        content = content
    )
}
