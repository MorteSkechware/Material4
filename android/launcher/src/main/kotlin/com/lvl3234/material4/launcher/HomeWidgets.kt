package com.lvl3234.material4.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.M4ButtonGroup
import com.lvl3234.material4.ui.M4ListRow
import com.lvl3234.material4.ui.M4LoadingIndicator
import com.lvl3234.material4.ui.M4Pill
import com.lvl3234.material4.ui.M4SearchField
import com.lvl3234.material4.ui.M4SegmentedList
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.m4Shape
import com.lvl3234.material4.widgets.WidgetGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Altura da pilha, em parte da altura da tela. */
enum class WidgetSize(internal val fraction: Float, @param:StringRes internal val label: Int) {
    Small(0.14f, R.string.home_widget_small),
    Medium(0.22f, R.string.home_widget_medium),
    Large(0.34f, R.string.home_widget_large);

    companion object {
        /** O menor tamanho em que cabe um widget com essa altura mínima. */
        fun fitting(minHeight: Dp, screenHeight: Dp) = entries.find { screenHeight * it.fraction >= minHeight } ?: Large
    }
}

data class HomeWidget(val id: Int, val size: WidgetSize)

/** O que a tela inicial precisa saber dos widgets do Android. */
class WidgetSupport(
    /** Desenha o widget e chama a função recebida quando a pessoa segura o dedo nele. */
    val view: @Composable (id: Int, onLongClick: () -> Unit) -> Unit,
    val label: (id: Int) -> String,
    /** null enquanto a lista ainda está sendo lida. */
    val groups: @Composable () -> List<WidgetGroup>?,
    val add: (AppWidgetProviderInfo) -> Unit,
    val remove: (id: Int) -> Unit,
    /** Abre os ajustes do widget, ou null se ele não tiver. */
    val configure: (id: Int) -> (() -> Unit)?
)

/** Pilha de widgets: um de cada vez, trocados ao deslizar para o lado. A altura segue o que está à vista. */
@Composable
internal fun WidgetStack(widgets: List<HomeWidget>, screenHeight: Dp, support: WidgetSupport, onLongClick: (HomeWidget) -> Unit) {
    val pager = rememberPagerState { widgets.size }
    var count by remember { mutableIntStateOf(widgets.size) }
    LaunchedEffect(widgets.size) {
        // Mostra o widget que acabou de ser colocado.
        if (widgets.size > count) pager.animateScrollToPage(widgets.lastIndex)
        count = widgets.size
    }
    val height by animateDpAsState(
        screenHeight * widgets[pager.currentPage.coerceIn(widgets.indices)].size.fraction, Material4Tokens.effects(), label = "home_widget_height"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(pager, Modifier.fillMaxWidth().height(height), pageSpacing = 16.dp, key = { widgets[it].id }) { page ->
            Box(Modifier.fillMaxSize().clip(m4Shape(28.dp)), propagateMinConstraints = true) {
                support.view(widgets[page].id) { onLongClick(widgets[page]) }
            }
        }
        if (widgets.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(widgets.size) { index ->
                    val active = index == pager.currentPage
                    Box(
                        Modifier
                            .size(if (active) 18.dp else 6.dp, 6.dp)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (active) 1f else 0.5f), M4Pill)
                    )
                }
            }
        }
    }
}

/** Painel que sobe do rodapé. Tocar fora chama [onDismiss]. */
@Composable
internal fun BottomPanel(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Material4Tokens.Surface.copy(alpha = 0.45f))
            .clickable(null, indication = null, onClickLabel = stringResource(R.string.home_close), onClick = onDismiss)
            .safeDrawingPadding()
            .padding(12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            // Sem ação: só impede que um toque dentro do painel o feche.
            modifier = Modifier.widthIn(max = 640.dp).clickable(null, indication = null) {},
            shape = m4Shape(36.dp),
            color = Material4Tokens.Surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    title, Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                content()
            }
        }
    }
}

/** Opções de segurar um espaço vazio. */
@Composable
internal fun HomeOptions(onAddWidget: () -> Unit, onWallpaper: () -> Unit, onDismiss: () -> Unit) {
    BottomPanel(stringResource(R.string.home_options), onDismiss) {
        M4SegmentedList(
            listOf(
                row(R.string.home_widget_add, R.drawable.ic_widget, onAddWidget),
                row(R.string.home_wallpaper, R.drawable.ic_wallpaper, onWallpaper)
            )
        )
    }
}

/** Opções de segurar um widget. */
@Composable
internal fun WidgetOptions(
    widget: HomeWidget,
    support: WidgetSupport,
    onResize: (WidgetSize) -> Unit,
    onAddWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    val configure = support.configure(widget.id)
    BottomPanel(support.label(widget.id), onDismiss) {
        M4ButtonGroup(WidgetSize.entries.map { stringResource(it.label) }, widget.size.ordinal, { onResize(WidgetSize.entries[it]) })
        M4SegmentedList(
            listOfNotNull(
                configure?.let { row(R.string.home_widget_configure, R.drawable.ic_rename) { onDismiss(); it() } },
                row(R.string.home_widget_add, R.drawable.ic_widget, onAddWidget),
                row(R.string.home_widget_remove, R.drawable.ic_uninstall) { onDismiss(); support.remove(widget.id) }
            )
        )
    }
}

@Composable
private fun row(@StringRes title: Int, icon: Int, onClick: () -> Unit) =
    M4ListRow(stringResource(title), icon = { Icon(painterResource(icon), null) }, onClick = onClick)

/** Lista de widgets dos apps instalados, com busca pelo nome do app. */
@Composable
internal fun WidgetPicker(support: WidgetSupport, appIcon: @Composable (DockAppItem) -> Unit) {
    val groups = support.groups()
    var query by remember { mutableStateOf("") }
    val found = remember(groups, query) {
        val apps = groups.orEmpty().map { it.app }.search(query)
        apps.map { app -> groups.orEmpty().first { it.app == app } }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f), contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.statusBarsPadding().imePadding().padding(top = 16.dp)) {
            M4SearchField(query, { query = it }, stringResource(R.string.home_widget_search), Modifier.padding(horizontal = 16.dp))
            if (groups == null) {
                M4LoadingIndicator(Modifier.padding(48.dp).align(Alignment.CenterHorizontally))
            } else if (found.isEmpty()) {
                Text(stringResource(R.string.home_widget_none), Modifier.padding(24.dp))
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp, top = 16.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                found.forEach { group ->
                    item(key = group.app.packageName, span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.padding(top = 12.dp).semantics(mergeDescendants = true) { heading() },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(32.dp), propagateMinConstraints = true) { appIcon(group.app) }
                            Text(group.app.label, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    items(group.providers, key = { it.provider.flattenToString() }) { WidgetCard(it) { support.add(it) } }
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(provider: AppWidgetProviderInfo, onClick: () -> Unit) {
    val context = LocalContext.current
    val preview by produceState<ImageBitmap?>(null, provider.provider) {
        value = withContext(Dispatchers.IO) {
            // A imagem vem de outro app: pode faltar, ou ser grande demais para a memória.
            runCatching {
                val drawable = provider.loadPreviewImage(context, 0) ?: provider.loadIcon(context, 0)
                val scale = minOf(1f, MaxPreviewPixels / maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight, 1))
                drawable.toBitmap(
                    (drawable.intrinsicWidth * scale).toInt().coerceAtLeast(1), (drawable.intrinsicHeight * scale).toInt().coerceAtLeast(1)
                ).asImageBitmap()
            }.getOrNull()
        }
    }
    val label = remember(provider.provider) { provider.loadLabel(context.packageManager).orEmpty() }
    Surface(onClick = onClick, shape = m4Shape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                preview?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
            }
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private const val MaxPreviewPixels = 480f
