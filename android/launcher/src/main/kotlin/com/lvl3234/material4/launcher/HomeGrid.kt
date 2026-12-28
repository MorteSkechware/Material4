package com.lvl3234.material4.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.m4Shape
import kotlin.math.abs
import kotlinx.coroutines.delay

/** Tempo parado sobre um lugar até os outros itens abrirem espaço. Sem ele, não daria para chegar ao meio e juntar. */
private const val ReorderDelayMillis = 220L

internal class HomeSlot(val area: HomeArea, val index: Int)

/** Onde fica cada lugar, em pixels. Serve tanto para desenhar quanto para saber onde o dedo está. */
internal class HomeSlots(
    private val width: Float,
    private val height: Float,
    private val rowHeight: Float,
    val panelHeight: Float,
    gap: Float,
    private val dockCount: Int,
    private val gridCount: Int,
    private val columns: Int = 4
) {
    private val gridBottom = height - panelHeight - gap
    private val gridTop = gridBottom - rows(gridCount) * rowHeight

    fun bounds(slot: HomeSlot): Rect = if (slot.area == HomeArea.Dock) {
        val cell = width / dockCount.coerceAtLeast(1)
        Rect(Offset(slot.index * cell, height - panelHeight), Size(cell, panelHeight))
    } else {
        val cell = width / columns
        val corner = Offset(slot.index % columns * cell, gridTop + slot.index / columns * rowHeight)
        Rect(corner, Size(cell, rowHeight))
    }

    /** Lugar sob [point]. O espaço vazio da grade vale como o lugar depois do último. */
    fun at(point: Offset): HomeSlot {
        val x = point.x.coerceIn(0f, width - 1f)
        if (point.y >= height - panelHeight) return HomeSlot(HomeArea.Dock, (x / width * dockCount).toInt())
        if (point.y < gridTop) return HomeSlot(HomeArea.Grid, gridCount)
        val row = ((point.y - gridTop) / rowHeight).toInt().coerceIn(0, (rows(gridCount) - 1).coerceAtLeast(0))
        return HomeSlot(HomeArea.Grid, (row * columns + (x / width * columns).toInt()).coerceAtMost(gridCount))
    }

    private fun rows(count: Int) = rows(count, columns)

    companion object {
        fun rows(count: Int, columns: Int) = (count + columns - 1) / columns
    }
}

/** O que está sendo arrastado: a posição do dedo e a organização se ele soltar agora. */
private class Drag(val key: String, start: Offset, val original: HomeLayout) {
    var finger by mutableStateOf(start)
    var preview by mutableStateOf(original)
}

/**
 * Apps e pastas da tela inicial. Segurar e arrastar muda de lugar; soltar no meio de outro junta os dois.
 *
 * @param cell desenho de um item, com o tamanho do ícone, se mostra o nome e se está sendo arrastado.
 */
@Composable
internal fun HomeGrid(
    layout: HomeLayout,
    iconSize: Dp,
    columns: Int,
    showLabels: Boolean,
    onLayoutChange: (HomeLayout) -> Unit,
    newFolder: (List<String>) -> HomeFolder,
    modifier: Modifier = Modifier,
    cell: @Composable (item: HomeItem, iconSize: Dp, showLabel: Boolean, isDragged: Boolean) -> Unit
) {
    var drag by remember { mutableStateOf<Drag?>(null) }
    val shown = drag?.preview ?: layout
    val change by rememberUpdatedState(onLayoutChange)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val width = constraints.maxWidth.toFloat()
        val panelWidth = maxWidth
        val labelHeight = if (showLabels) with(density) { 18.sp.toDp() } + 14.dp else 14.dp
        val rows = maxOf(HomeSlots.rows(layout.grid.size, columns), HomeSlots.rows(shown.grid.size, columns))
        // Em telas baixas os ícones diminuem, para todas as fileiras caberem.
        val fitting = (maxHeight - PanelPadding * 2 - Gap - labelHeight * rows) / (rows + 1)
        val size = minOf(iconSize, fitting).coerceAtLeast(28.dp)

        fun slots(of: HomeLayout) = with(density) {
            HomeSlots(
                width, constraints.maxHeight.toFloat(), (size + labelHeight).toPx(),
                (size + PanelPadding * 2).toPx(), Gap.toPx(), of.dock.size, of.grid.size, columns
            )
        }

        val slots = slots(shown)
        val mirror = { point: Offset -> if (rtl) Offset(width - point.x, point.y) else point }

        /** Item sob o dedo que receberia o arrastado em uma pasta, ou null se ele só mudaria de lugar. */
        fun mergeTarget(current: Drag): HomeItem? {
            val now = slots(current.preview)
            val point = mirror(current.finger)
            val slot = now.at(point)
            val target = current.preview[slot.area].getOrNull(slot.index) ?: return null
            if (target.key == current.key || current.original.find(current.key) !is HomeApp) return null
            val center = iconCenter(now.bounds(slot), slot.area, with(density) { size.toPx() })
            val reach = with(density) { size.toPx() } * 0.36f
            return target.takeIf { abs(point.x - center.x) < reach && abs(point.y - center.y) < reach }
        }

        /** Como a tela fica se o dedo soltar agora, mesmo antes de os outros abrirem espaço. */
        fun drop(current: Drag): HomeLayout {
            mergeTarget(current)?.let { return current.preview.merge(current.key, it.key, newFolder) }
            val slot = slots(current.preview).at(mirror(current.finger))
            val isPlaced = current.preview[slot.area].getOrNull(slot.index)?.key == current.key
            return if (isPlaced) current.preview else current.original.move(current.key, slot.area, slot.index)
        }

        val current by rememberUpdatedState(layout)
        val findSlots by rememberUpdatedState(::slots)
        val findDrop by rememberUpdatedState(::drop)
        val merging = drag?.let { mergeTarget(it) }

        drag?.let { active ->
            val slot = slots.at(mirror(active.finger))
            LaunchedEffect(slot.area, slot.index, merging?.key) {
                if (merging != null || shown[slot.area].getOrNull(slot.index)?.key == active.key) return@LaunchedEffect
                delay(ReorderDelayMillis)
                active.preview = active.original.move(active.key, slot.area, slot.index)
            }
        }

        Box(
            Modifier
                .size(maxWidth, maxHeight)
                .pointerInput(rtl) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val start = findSlots(current).at(mirror(down.position))
                        val item = current[start.area].getOrNull(start.index) ?: return@awaitEachGesture
                        val slop = viewConfiguration.touchSlop
                        val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                            } while (event != null && event.pressed && (event.position - down.position).getDistance() < slop)
                        }
                        if (ended != null) return@awaitEachGesture

                        // O toque longo já abriu o menu do item. Mover o dedo troca o menu pelo arraste.
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                            val active = drag
                            if (event.isConsumed) break // O sistema cancelou o toque.
                            if (event.changedToUpIgnoreConsumed()) {
                                if (active != null) {
                                    event.consume()
                                    val result = findDrop(active)
                                    if (result != current) change(result)
                                }
                                break
                            }
                            if (active != null) {
                                active.finger = event.position
                            } else if ((event.position - down.position).getDistance() >= slop) {
                                drag = Drag(item.key, event.position, current)
                            }
                            if (drag != null) event.consume()
                        }
                        drag = null
                    }
                }
        ) {
            if (shown.dock.isNotEmpty() || drag != null) {
                Surface(
                    Modifier.align(Alignment.BottomCenter).size(panelWidth, size + PanelPadding * 2),
                    shape = m4Shape(32.dp), color = Glass
                ) {}
            }
            HomeArea.entries.forEach { area ->
                shown[area].forEachIndexed { index, item ->
                    key(item.key) {
                        val bounds = slots.bounds(HomeSlot(area, index))
                        val left = if (rtl) width - bounds.right else bounds.left
                        PlacedItem(
                            target = Offset(left, bounds.top),
                            finger = drag?.takeIf { it.key == item.key }?.let { active ->
                                { active.finger - Offset(bounds.width / 2f, iconCenter(bounds, area, with(density) { size.toPx() }).y - bounds.top) }
                            },
                            // Ao juntar, o arrastado encolhe sobre o outro, que cresce para recebê-lo.
                            scale = when (item.key) {
                                merging?.key -> 1.14f
                                drag?.key -> if (merging != null) 0.6f else 1.14f
                                else -> 1f
                            },
                            onMove = { step -> change(layout.move(item.key, area, index + step)) },
                            modifier = with(density) { Modifier.size(bounds.width.toDp(), bounds.height.toDp()) },
                            contentAlignment = if (area == HomeArea.Dock) Alignment.Center else Alignment.TopCenter
                        ) {
                            cell(item, size, showLabels && area == HomeArea.Grid && drag?.key != item.key, drag?.key == item.key)
                        }
                    }
                }
            }
        }
    }
}

private val PanelPadding = 14.dp
private val Gap = 12.dp

/** No painel o ícone fica no meio; na grade, no alto, com o nome embaixo. */
private fun iconCenter(bounds: Rect, area: HomeArea, icon: Float): Offset =
    if (area == HomeArea.Dock) bounds.center else Offset(bounds.center.x, bounds.top + icon / 2f)

/** Desliza até [target] quando ele muda, ou segue [finger] durante o arraste. */
@Composable
private fun PlacedItem(
    target: Offset,
    finger: (() -> Offset)?,
    scale: Float,
    onMove: (Int) -> Unit,
    modifier: Modifier,
    contentAlignment: Alignment,
    content: @Composable () -> Unit
) {
    val position = remember { Animatable(target, Offset.VectorConverter) }
    val latestFinger by rememberUpdatedState(finger)
    val dragged = finger != null
    LaunchedEffect(dragged, if (dragged) Offset.Zero else target) {
        if (dragged) {
            snapshotFlow { latestFinger?.invoke() }.collect { if (it != null) position.snapTo(it) }
        } else {
            position.animateTo(target, Material4Tokens.motion())
        }
    }
    val shownScale = animateFloatAsState(scale, Material4Tokens.motion(), label = "home_item_scale")
    val before = stringResource(R.string.home_move_before)
    val after = stringResource(R.string.home_move_after)
    Box(
        modifier = Modifier
            .zIndex(if (dragged) 1f else 0f)
            .offset { position.value.round() }
            .graphicsLayer {
                scaleX = shownScale.value
                scaleY = shownScale.value
                alpha = if (dragged) 0.9f else 1f
            }
            .then(modifier)
            // Para quem usa leitor de tela, sem precisar arrastar.
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(before) { onMove(-1); true },
                    CustomAccessibilityAction(after) { onMove(1); true }
                )
            },
        contentAlignment = contentAlignment
    ) { content() }
}
