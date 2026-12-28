package com.lvl3234.material4.ui

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Part(onClick, enabled, RoundedCornerShape(topStart = 22.dp, topEnd = 6.dp, bottomEnd = 4.dp, bottomStart = 8.dp), 22, Modifier.weight(1f, fill = false)) {
            Text(text)
        }
        Box {
            Part(
                { open.targetState = !open.targetState }, enabled,
                RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 8.dp, bottomStart = 4.dp), 12,
                Modifier.semantics { contentDescription = more }
            ) {
                Icon(painterResource(R.drawable.m4_ic_expand), null, Modifier.graphicsLayer { rotationZ = turn.value })
            }
            AnchoredCard(open, label = text) {
                Column(Modifier.width(IntrinsicSize.Max).padding(vertical = 8.dp)) {
                    actions.forEach { action ->
                        Text(
                            text = action.label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { open.targetState = false; action.onClick() }
                                .heightIn(min = 48.dp)
                                .wrapContentHeight()
                                .padding(horizontal = 24.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Part(
    onClick: () -> Unit,
    enabled: Boolean,
    shape: Shape,
    sidePadding: Int,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    LevelButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        loading = false,
        progress = null,
        restLevel = 1f,
        pressedLevel = 0.72f,
        shape = shape,
        contentPadding = PaddingValues(horizontal = sidePadding.dp, vertical = 12.dp),
        body = colors.surfaceContainerHigh,
        accent = colors.primary,
        onAccent = colors.onPrimary,
        contentColor = colors.primary,
        rim = lerp(colors.primary, Color.White, 0.6f)
    ) { Box(contentAlignment = Alignment.Center) { content() } }
}
