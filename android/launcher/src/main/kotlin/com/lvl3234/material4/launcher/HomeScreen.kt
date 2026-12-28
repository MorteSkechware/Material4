package com.lvl3234.material4.launcher

import android.text.format.DateFormat
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.apps.AppInstall
import com.lvl3234.material4.apps.loadAppIcon
import com.lvl3234.material4.apps.pick
import com.lvl3234.material4.ui.AppIconProgress
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.HoldableIcon
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4IconAction
import com.lvl3234.material4.ui.M4IconButton
import com.lvl3234.material4.ui.M4SearchField
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.ProgressCaption
import com.lvl3234.material4.ui.RotaryAppDockSheet
import com.lvl3234.material4.ui.m4HeadShape
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class HomeLayer { Home, Apps, Dock }

@Immutable
class HomeActions(
    val open: (DockAppItem) -> Unit,
    val info: (DockAppItem) -> Unit,
    val uninstall: (DockAppItem) -> Unit,
    val togglePin: (DockAppItem) -> Unit,
    val setAsHome: () -> Unit
)

/**
 * Tela inicial: relógio, instalações em andamento e apps fixados sobre o papel de parede.
 * Arrastar para cima abre a lista com busca.
 *
 * @param apps null enquanto a lista ainda está sendo lida.
 */
@Composable
fun HomeScreen(
    apps: List<DockAppItem>?,
    pinned: List<String>,
    installs: List<AppInstall>,
    isDefault: Boolean,
    tierConfig: DeviceTierConfig,
    layer: HomeLayer,
    onLayerChange: (HomeLayer) -> Unit,
    actions: HomeActions,
    icon: @Composable (DockAppItem) -> Unit
) {
    val pinnedApps = remember(apps, pinned) { if (pinned.isEmpty()) emptyList() else apps.orEmpty().pick(pinned) }
    val openApps by rememberUpdatedState { onLayerChange(HomeLayer.Apps) }

    // Na tela inicial, voltar não leva a lugar nenhum.
    BackHandler { onLayerChange(HomeLayer.Home) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Scrim.copy(alpha = 0.55f), Scrim.copy(alpha = 0.25f), Scrim.copy(alpha = 0.7f))))
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -48.dp.toPx()) openApps() }
                ) { _, amount -> dragged += amount }
            }
    ) {
        // Sai de cena com a lista aberta, para não aparecer por baixo nem ser lida em voz alta duas vezes.
        AnimatedVisibility(
            visible = layer != HomeLayer.Apps,
            enter = fadeIn(Material4Tokens.effects()),
            exit = fadeOut(Material4Tokens.effects())
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(
                    modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Clock()
                    if (!isDefault) SetAsHome(actions.setAsHome)
                    installs.firstOrNull()?.let { Install(it) }
                    Spacer(Modifier.weight(1f))
                    if (apps != null && pinnedApps.isEmpty()) {
                        Text(stringResource(R.string.home_pin_hint), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                    }
                    pinnedApps.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { app -> AppCell(app, true, actions, Modifier.weight(1f), icon) }
                            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        M4IconButton(stringResource(R.string.home_all_apps), { onLayerChange(HomeLayer.Apps) }, size = 56.dp) {
                            Icon(painterResource(R.drawable.ic_apps), null)
                        }
                        M4IconButton(stringResource(R.string.home_dock), { onLayerChange(HomeLayer.Dock) }, size = 56.dp) {
                            Icon(painterResource(R.drawable.ic_dock), null)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = layer == HomeLayer.Apps,
            enter = slideInVertically(Material4Tokens.motion()) { it } + fadeIn(Material4Tokens.effects()),
            exit = slideOutVertically(Material4Tokens.effects()) { it } + fadeOut(Material4Tokens.effects())
        ) {
            AppList(apps.orEmpty(), pinned, actions, icon)
        }

        val labels = actionLabels()
        RotaryAppDockSheet(
            visible = layer == HomeLayer.Dock,
            apps = pinnedApps.ifEmpty { apps.orEmpty() },
            enteringFromBottom = true,
            tierConfig = tierConfig,
            onSelectApp = { onLayerChange(HomeLayer.Home); actions.open(it) },
            onDismiss = { onLayerChange(HomeLayer.Home) },
            actions = { iconActions(it, it.packageName in pinned, actions, labels) },
            icon = { Box(Modifier.size(44.dp), propagateMinConstraints = true) { icon(it) } }
        )
    }
}

private val Scrim = Material4Tokens.Surface

@Composable
private fun Clock() {
    val context = LocalContext.current
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) { SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(DateFormat.getTimeFormat(context).format(now), style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(date.format(now), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SetAsHome(onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.home_set_body), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        M4Button(stringResource(R.string.home_set_title), onClick)
    }
}

@Composable
private fun Install(install: AppInstall) {
    val title = stringResource(R.string.home_installing, install.label)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AppIconProgress(install.progress, title, size = 88.dp) {
            val bitmap = remember(install.icon) { install.icon?.asImageBitmap() }
            if (bitmap != null) Image(bitmap, null) else Icon(painterResource(com.lvl3234.material4.R.drawable.m4_ic_head), null, tint = MaterialTheme.colorScheme.primary)
        }
        ProgressCaption(title, "${(install.progress * 100).toInt()}%")
    }
}

@Composable
private fun AppList(
    apps: List<DockAppItem>,
    pinned: List<String>,
    actions: HomeActions,
    icon: @Composable (DockAppItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val found = remember(apps, query) { apps.search(query) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
        Column(Modifier.statusBarsPadding().imePadding().padding(top = 16.dp)) {
            M4SearchField(
                value = query,
                onValueChange = { query = it },
                label = stringResource(R.string.home_search),
                modifier = Modifier.padding(horizontal = 20.dp),
                onSearch = { found.firstOrNull()?.let(actions.open) }
            )
            if (found.isEmpty() && query.isNotBlank()) {
                Text(stringResource(R.string.home_no_results), Modifier.padding(24.dp))
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(80.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 20.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(found, key = { it.packageName }) { app ->
                    AppCell(app, app.packageName in pinned, actions, Modifier.animateItem(), icon)
                }
            }
        }
    }
}

@Composable
private fun AppCell(
    app: DockAppItem,
    pinned: Boolean,
    actions: HomeActions,
    modifier: Modifier,
    icon: @Composable (DockAppItem) -> Unit
) {
    HoldableIcon(
        label = app.label,
        onClick = { actions.open(app) },
        preview = { icon(app) },
        modifier = modifier,
        actions = iconActions(app, pinned, actions, actionLabels())
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = m4HeadShape(top = 26.dp, bottom = 13.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
            ) {
                Box(Modifier.padding(10.dp).size(42.dp), propagateMinConstraints = true) { icon(app) }
            }
            Text(
                text = app.label,
                modifier = Modifier.padding(horizontal = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private class ActionLabels(val open: String, val pin: String, val unpin: String, val info: String, val uninstall: String)

@Composable
private fun actionLabels() = ActionLabels(
    stringResource(R.string.home_open), stringResource(R.string.home_pin), stringResource(R.string.home_unpin),
    stringResource(R.string.home_info), stringResource(R.string.home_uninstall)
)

private fun iconActions(app: DockAppItem, pinned: Boolean, actions: HomeActions, labels: ActionLabels) = listOf(
    M4IconAction(labels.open) { actions.open(app) },
    M4IconAction(if (pinned) labels.unpin else labels.pin) { actions.togglePin(app) },
    M4IconAction(labels.info) { actions.info(app) },
    M4IconAction(labels.uninstall) { actions.uninstall(app) }
)

/** Ícones já lidos, para rolar a lista sem ler tudo de novo. */
private val IconCache = LruCache<String, ImageBitmap>(200)

@Composable
fun AppIcon(app: DockAppItem) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 64.dp.roundToPx() }
    val bitmap by produceState(IconCache[app.packageName], app.packageName) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { loadAppIcon(context, app.packageName, sizePx) }
                ?.also { IconCache.put(app.packageName, it) }
        }
    }
    Box { bitmap?.let { Image(it, contentDescription = null, Modifier.fillMaxSize()) } }
}
