package com.lvl3234.material4.ui

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.lvl3234.material4.R

/**
 * Opção de um menu.
 *
 * @param icon desenho no fim da linha.
 * @param destructive mostra em vermelho, para ações que não podem ser desfeitas.
 */
class M4IconAction(
    val label: String,
    val icon: (@Composable () -> Unit)? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

private val PreviewSize = 56.dp
/** Folga em volta do cartão, para a sombra e a mola não serem cortadas pela janela. */
private val CardMargin = 12.dp

/**
 * Ícone que afunda de leve ao toque. Ao segurar, ele aparece maior em um cartão logo acima, com o nome
 * e as [actions], uma por linha. Sem espaço acima, o cartão aparece abaixo. Tocar fora ou voltar fecha.
 *
 * @param moreActions opções lidas só com o cartão aberto, mostradas antes de [actions].
 * @param isDragged fecha o cartão quando o ícone passa a ser arrastado.
 * @param preview desenho mostrado no cartão. Deve ocupar todo o espaço que recebe.
 * @param content o ícone na tela.
 */
@Composable
fun HoldableIcon(
    label: String,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<M4IconAction> = emptyList(),
    moreActions: @Composable () -> List<M4IconAction> = { emptyList() },
    isDragged: Boolean = false,
    content: @Composable () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val open = remember { MutableTransitionState(false) }
    LaunchedEffect(isDragged) { if (isDragged) open.targetState = false }
    val scale = animateFloatAsState(
        if (pressed && !open.targetState) 0.9f else 1f, Material4Tokens.motion(), label = "m4_icon_press"
    )

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .combinedClickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.m4_icon_options),
                onLongClick = { open.targetState = true },
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
        PreviewCard(label, open, actions, moreActions, preview)
    }
}

@Composable
private fun PreviewCard(
    label: String,
    open: MutableTransitionState<Boolean>,
    actions: List<M4IconAction>,
    moreActions: @Composable () -> List<M4IconAction>,
    preview: @Composable () -> Unit
) {
    AnchoredCard(open, label) {
        Column(Modifier.width(IntrinsicSize.Max).widthIn(min = 220.dp, max = 280.dp)) {
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 20.dp, top = 16.dp, bottom = if (actions.isEmpty()) 16.dp else 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(PreviewSize), propagateMinConstraints = true) { preview() }
                Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val more = moreActions()
            if (more.isNotEmpty()) {
                ActionRows(more, Modifier.fillMaxWidth()) { open.targetState = false }
                HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outline)
            }
            if (actions.isNotEmpty()) ActionRows(actions, Modifier.fillMaxWidth()) { open.targetState = false }
        }
    }
}

/** Opções de um cartão, uma por linha, com o ícone no fim. */
@Composable
internal fun ActionRows(actions: List<M4IconAction>, modifier: Modifier = Modifier.width(IntrinsicSize.Max), onClose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.widthIn(min = 200.dp).padding(8.dp)) {
        actions.forEach { action ->
            CompositionLocalProvider(LocalContentColor provides if (action.destructive) colors.errorText else colors.onSurface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(m4Shape(16.dp))
                        .clickable(role = Role.Button) { onClose(); action.onClick() }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(action.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    action.icon?.let { Box(Modifier.size(22.dp), propagateMinConstraints = true) { it() } }
                }
            }
        }
    }
}

/** Cartão que cresce a partir do elemento em que está, logo acima dele. Tocar fora ou voltar fecha. */
@Composable
internal fun AnchoredCard(open: MutableTransitionState<Boolean>, label: String, content: @Composable () -> Unit) {
    if (!open.currentState && !open.targetState) return
    var origin by remember { mutableStateOf(TransformOrigin(0.5f, 1f)) }
    val margin = with(LocalDensity.current) { CardMargin.roundToPx() }
    val position = remember(margin) { AboveAnchor(margin) { origin = it } }
    val shown = rememberTransition(open, label = "m4_icon_preview")
        .animateFloat({ Material4Tokens.motion() }, label = "m4_icon_preview_shown") { if (it) 1f else 0f }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = { open.targetState = false },
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = Modifier
                .graphicsLayer {
                    // Cresce a partir do ícone pressionado.
                    transformOrigin = origin
                    scaleX = 0.5f + 0.5f * shown.value
                    scaleY = scaleX
                    alpha = shown.value.coerceIn(0f, 1f)
                }
                .padding(CardMargin)
                .semantics { paneTitle = label },
            shape = m4Shape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = if (LocalM4Glow.current) 8.dp else 0.dp
        ) {
            content()
        }
    }
}

/** Centraliza o cartão acima do ícone, sem sair da tela. [margin] é a folga já incluída no conteúdo. */
internal class AboveAnchor(
    private val margin: Int,
    private val onOrigin: (TransformOrigin) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val center = anchorBounds.center.x
        val x = (center - popupContentSize.width / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val above = anchorBounds.top - popupContentSize.height
        val fitsAbove = above + margin >= 0
        val pivotX = if (popupContentSize.width == 0) 0.5f else (center - x) / popupContentSize.width.toFloat()
        onOrigin(TransformOrigin(pivotX, if (fitsAbove) 1f else 0f))
        return IntOffset(x, if (fitsAbove) above else anchorBounds.bottom)
    }
}
