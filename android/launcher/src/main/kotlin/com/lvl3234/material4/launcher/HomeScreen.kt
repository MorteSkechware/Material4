package com.lvl3234.material4.launcher

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lvl3234.material4.apps.AppInstall
import com.lvl3234.material4.apps.pick
import com.lvl3234.material4.ui.AppIconProgress
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.HoldableIcon
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4IconAction
import com.lvl3234.material4.ui.M4Pill
import com.lvl3234.material4.ui.M4SearchField
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.RotaryAppDockSheet
import com.lvl3234.material4.ui.m4Shape
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.delay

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
 * Tela inicial sobre o papel de parede: relógio, instalações em andamento, apps fixados e busca.
 * Os quatro primeiros fixados ficam no painel de baixo. Arrastar para cima abre a lista de apps.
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

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to Scrim.copy(alpha = 0.45f), 0.35f to Color.Transparent, 0.6f to Color.Transparent, 1f to Scrim.copy(alpha = 0.6f)))
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = { if (dragged < -48.dp.toPx()) openApps() }
                ) { _, amount -> dragged += amount }
            }
    ) {
        val iconSize = iconSize(maxWidth, HomeColumns)
        // Sai de cena com a lista ou o dock abertos, para nada aparecer por baixo nem ser lido em voz alta duas vezes.
        AnimatedVisibility(
            visible = layer == HomeLayer.Home,
            enter = fadeIn(Material4Tokens.effects()) + scaleIn(Material4Tokens.motion(), initialScale = 0.94f),
            exit = fadeOut(Material4Tokens.effects()) + scaleOut(Material4Tokens.effects(), targetScale = 0.94f)
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(
                    modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp).padding(top = 32.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Clock()
                    if (!isDefault) SetAsHome(actions.setAsHome)
                    installs.firstOrNull()?.let { Install(it) }
                    Spacer(Modifier.weight(1f))
                    pinnedApps.drop(HomeColumns).chunked(HomeColumns).forEach { AppRow(it, iconSize, true, actions, icon) }
                    if (pinnedApps.isNotEmpty()) {
                        Surface(shape = m4Shape(32.dp), color = Glass) {
                            AppRow(pinnedApps.take(HomeColumns), iconSize, false, actions, icon, Modifier.padding(vertical = 14.dp))
                        }
                    } else if (apps != null) {
                        Text(stringResource(R.string.home_pin_hint), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                    SearchBar(onSearch = openApps, onDock = { onLayerChange(HomeLayer.Dock) })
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

        val looks = actionLooks()
        RotaryAppDockSheet(
            visible = layer == HomeLayer.Dock,
            apps = pinnedApps.ifEmpty { apps.orEmpty() },
            enteringFromBottom = true,
            tierConfig = tierConfig,
            onSelectApp = { onLayerChange(HomeLayer.Home); actions.open(it) },
            onDismiss = { onLayerChange(HomeLayer.Home) },
            actions = { iconActions(it, it.packageName in pinned, actions, looks) },
            icon = icon
        )
    }
}

private val Scrim = Material4Tokens.Surface
private val Glass = Material4Tokens.SurfaceContainer.copy(alpha = 0.72f)
private const val HomeColumns = 4

/** Ícone proporcional à coluna, para telas largas ou com zoom baixo não ficarem com ícones perdidos no espaço. */
private fun iconSize(width: Dp, columns: Int): Dp = ((width - 32.dp) / columns * 0.68f).coerceIn(48.dp, 80.dp)

/** Fileira de até [HomeColumns] apps, sem nomes quando está no painel. */
@Composable
private fun AppRow(
    apps: List<DockAppItem>,
    iconSize: Dp,
    showLabels: Boolean,
    actions: HomeActions,
    icon: @Composable (DockAppItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth()) {
        apps.forEach { app -> AppCell(app, true, iconSize, showLabels, actions, Modifier.weight(1f), icon) }
        if (showLabels) repeat(HomeColumns - apps.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun SearchBar(onSearch: () -> Unit, onDock: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = onSearch, modifier = Modifier.weight(1f), shape = M4Pill, color = Glass) {
            Row(
                modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(com.lvl3234.material4.R.drawable.m4_ic_search), null, Modifier.size(22.dp))
                Text(stringResource(R.string.home_search), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Surface(
            onClick = onDock,
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(painterResource(R.drawable.ic_dock), stringResource(R.string.home_dock), Modifier.padding(16.dp))
        }
    }
}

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
    Column(Modifier.padding(horizontal = 12.dp)) {
        Text(
            DateFormat.getTimeFormat(context).format(now),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp, lineHeight = 88.sp)
        )
        Text(date.format(now), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SetAsHome(onClick: () -> Unit) {
    Surface(shape = m4Shape(28.dp), color = Glass) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.home_set_body))
            M4Button(stringResource(R.string.home_set_title), onClick, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Install(install: AppInstall) {
    val title = stringResource(R.string.home_installing, install.label)
    Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconProgress(install.progress, title, size = 72.dp) {
            val bitmap = remember(install.icon) { install.icon?.asImageBitmap() }
            if (bitmap != null) {
                Image(bitmap, null)
            } else {
                Icon(painterResource(com.lvl3234.material4.R.drawable.m4_ic_head), null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text("${(install.progress * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        }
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
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)) {
        Column(Modifier.statusBarsPadding().imePadding().padding(top = 16.dp)) {
            M4SearchField(
                value = query,
                onValueChange = { query = it },
                label = stringResource(R.string.home_search),
                modifier = Modifier.padding(horizontal = 16.dp),
                onSearch = { found.firstOrNull()?.let(actions.open) }
            )
            if (found.isEmpty() && query.isNotBlank()) {
                Text(stringResource(R.string.home_no_results), Modifier.padding(24.dp))
            }
            BoxWithConstraints {
                val columns = if (maxWidth < 420.dp) 4 else if (maxWidth < 840.dp) 5 else 8
                val iconSize = iconSize(maxWidth, columns)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 24.dp,
                        bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(found, key = { it.packageName }) { app ->
                        AppCell(app, app.packageName in pinned, iconSize, true, actions, Modifier.animateItem(), icon)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppCell(
    app: DockAppItem,
    pinned: Boolean,
    iconSize: Dp,
    showLabel: Boolean,
    actions: HomeActions,
    modifier: Modifier,
    icon: @Composable (DockAppItem) -> Unit
) {
    HoldableIcon(
        label = app.label,
        onClick = { actions.open(app) },
        preview = { icon(app) },
        modifier = if (showLabel) modifier else modifier.semantics { contentDescription = app.label },
        actions = iconActions(app, pinned, actions, actionLooks())
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(iconSize), propagateMinConstraints = true) { icon(app) }
            if (showLabel) {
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
}

/** Nome e desenho de uma opção do menu. */
private class ActionLook(val label: String, @param:DrawableRes val drawable: Int)

private class ActionLooks(val open: ActionLook, val pin: ActionLook, val unpin: ActionLook, val info: ActionLook, val uninstall: ActionLook)

@Composable
private fun actionLooks() = ActionLooks(
    open = ActionLook(stringResource(R.string.home_open), R.drawable.ic_open),
    pin = ActionLook(stringResource(R.string.home_pin), R.drawable.ic_pin),
    unpin = ActionLook(stringResource(R.string.home_unpin), R.drawable.ic_unpin),
    info = ActionLook(stringResource(R.string.home_info), R.drawable.ic_info),
    uninstall = ActionLook(stringResource(R.string.home_uninstall), R.drawable.ic_uninstall)
)

private fun iconActions(app: DockAppItem, pinned: Boolean, actions: HomeActions, looks: ActionLooks): List<M4IconAction> {
    fun action(look: ActionLook, destructive: Boolean = false, run: (DockAppItem) -> Unit) =
        M4IconAction(look.label, { Icon(painterResource(look.drawable), null) }, destructive) { run(app) }
    return listOf(
        action(looks.open, run = actions.open),
        action(if (pinned) looks.unpin else looks.pin, run = actions.togglePin),
        action(looks.info, run = actions.info),
        action(looks.uninstall, destructive = true, run = actions.uninstall)
    )
}
