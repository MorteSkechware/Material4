package com.lvl3234.material4.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R
import kotlinx.coroutines.launch

/** Painel que sobe do rodapé, por cima da tela. Tocar fora ou arrastar para baixo chama [onDismiss]. */
@Composable
fun M4Sheet(title: String, onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val dragged = remember { Animatable(0f) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Material4Tokens.Surface.copy(alpha = 0.6f))
            .clickable(null, indication = null, onClickLabel = stringResource(R.string.m4_close), onClick = onDismiss)
            .safeDrawingPadding()
            .padding(12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .graphicsLayer { translationY = dragged.value }
                .draggable(
                    rememberDraggableState { scope.launch { dragged.snapTo((dragged.value + it).coerceAtLeast(0f)) } },
                    Orientation.Vertical,
                    onDragStopped = { velocity ->
                        if (dragged.value > 300f || velocity > 1500f) onDismiss() else dragged.animateTo(0f, Material4Tokens.motion())
                    }
                )
                // Sem ação: só impede que um toque dentro do painel o feche.
                .clickable(null, indication = null) {},
            shape = m4Shape(36.dp),
            color = Material4Tokens.Surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    title, Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                content()
            }
        }
    }
}
