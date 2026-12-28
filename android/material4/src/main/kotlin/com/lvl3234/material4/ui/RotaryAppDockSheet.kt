package com.lvl3234.material4.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

data class DockAppItem(
    val packageName: String,
    val label: String
)

/** Folga entre os apps e a borda do disco. */
private val DiscMargin = 18.dp
private const val FlingSeconds = 0.12f
private const val FlingTimeoutMillis = 60L

/**
 * Dock circular. O usuário gira a roda com o dedo e toca em um app para abrir.
 * Segurar um app mostra o ícone maior logo acima, com as opções de [actions].
 * Tocar fora da roda ou voltar chama [onDismiss].
 *
 * @param enteringFromBottom direção da transição: true entra por baixo, false entra por cima.
 * @param icon desenho de cada app, que ocupa todo o espaço recebido. O padrão mostra a inicial.
 */
@Composable
fun RotaryAppDockSheet(
    visible: Boolean,
    apps: List<DockAppItem>,
    enteringFromBottom: Boolean,
    tierConfig: DeviceTierConfig,
    onSelectApp: (DockAppItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actions: (DockAppItem) -> List<M4IconAction> = { emptyList() },
    icon: @Composable (DockAppItem) -> Unit = { DockInitial(it) }
) {
    val direction = if (enteringFromBottom) 1 else -1

    BackHandler(enabled = visible, onBack = onDismiss)

    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClickLabel = stringResource(R.string.m4_dock_close),
                        onClick = onDismiss
                    )
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(if (enteringFromBottom) Alignment.BottomCenter else Alignment.TopCenter),
            enter = slideInVertically(Material4Tokens.motion()) { it * direction } + fadeIn(),
            exit = slideOutVertically(Material4Tokens.motion()) { it * direction } + fadeOut()
        ) {
            RotaryWheel(apps, tierConfig, onSelectApp, actions, icon)
        }
    }
}

@Composable
private fun RotaryWheel(
    apps: List<DockAppItem>,
    tierConfig: DeviceTierConfig,
    onSelectApp: (DockAppItem) -> Unit,
    actions: (DockAppItem) -> List<M4IconAction>,
    icon: @Composable (DockAppItem) -> Unit
) {
    if (apps.isEmpty()) return
    val scope = rememberCoroutineScope()
    // Posição em unidades de app: 2f deixa o terceiro app no topo.
    val position = remember { Animatable(0f) }
    val focused by remember(apps) { derivedStateOf { apps[position.value.roundToInt().mod(apps.size)] } }
    val slotCount = minOf(apps.size, tierConfig.maxVisibleDockItems)
    val degreesPerApp = 360f / slotCount

    fun settle(target: Int) {
        scope.launch {
            position.animateTo(target.toFloat(), Material4Tokens.motion())
        }
    }

    val next = stringResource(R.string.m4_dock_next)
    val previous = stringResource(R.string.m4_dock_previous)

    BoxWithConstraints(
        modifier = Modifier.navigationBarsPadding().padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Acompanha a largura, para a roda não ficar perdida em telas largas ou com zoom baixo.
        val itemSize = (maxWidth * 0.17f).coerceIn(48.dp, 84.dp)
        val radius = minOf(itemSize * 2.2f, (maxWidth - itemSize) / 2 - DiscMargin)
        Box(
            modifier = Modifier
                .size((radius + DiscMargin) * 2 + itemSize)
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f), CircleShape)
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(next) { settle(position.value.roundToInt() + 1); true },
                        CustomAccessibilityAction(previous) { settle(position.value.roundToInt() - 1); true }
                    )
                }
                .pointerInput(apps, slotCount) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    // Perto do centro, um movimento mínimo viraria um giro enorme.
                    val deadZone = size.width / 8f
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                            ?: return@awaitEachGesture
                        scope.launch { position.stop() }

                        var velocity = 0f
                        var lastMove = start.uptimeMillis
                        val finished = drag(start.id) { change ->
                            val from = change.previousPosition - center
                            val to = change.position - center
                            change.consume()
                            if (minOf(from.getDistance(), to.getDistance()) < deadZone) return@drag
                            val moved = -sweepDegrees(from.x, from.y, to.x, to.y) / degreesPerApp
                            velocity = moved * 1000f / (change.uptimeMillis - lastMove).coerceAtLeast(1)
                            lastMove = change.uptimeMillis
                            scope.launch { position.snapTo(position.value + moved) }
                        }
                        // Parar o dedo antes de soltar cancela o impulso.
                        val released = currentEvent.changes.first().uptimeMillis
                        val fling = if (finished && released - lastMove < FlingTimeoutMillis) velocity * FlingSeconds else 0f
                        scope.launch { settle((position.value + fling).roundToInt()) }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = focused.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = radius)
            )

            // Só recompõe quando muda o conjunto de apps visíveis; o giro é aplicado no layout.
            val visibleApps by remember(apps, slotCount) {
                derivedStateOf { wheelSlots(position.value, apps.size, slotCount).map { it.appIndex }.sorted() }
            }
            visibleApps.forEach { appIndex ->
                val app = apps[appIndex]
                key(app.packageName) {
                    fun angle() = wheelSlots(position.value, apps.size, slotCount)
                        .firstOrNull { it.appIndex == appIndex }?.angle ?: 180f

                    HoldableIcon(
                        label = app.label,
                        onClick = { onSelectApp(app) },
                        preview = { icon(app) },
                        actions = actions(app),
                        modifier = Modifier
                            .offset {
                                val rad = Math.toRadians(angle().toDouble())
                                val r = radius.toPx()
                                IntOffset((sin(rad) * r).roundToInt(), (-cos(rad) * r).roundToInt())
                            }
                            .graphicsLayer {
                                // O app no topo é o que está em foco: maior que os outros.
                                val near = (1f - abs(angle()) / degreesPerApp).coerceIn(0f, 1f)
                                scaleX = 0.88f + 0.24f * near
                                scaleY = scaleX
                            }
                            .size(itemSize)
                            .semantics { contentDescription = app.label }
                    ) {
                        Box(Modifier.size(itemSize), propagateMinConstraints = true) { icon(app) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockInitial(app: DockAppItem) {
    Box(Modifier.background(MaterialTheme.colorScheme.outline, m4Shape(16.dp)), contentAlignment = Alignment.Center) {
        Text(
            text = app.label.take(1).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
