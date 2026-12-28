package com.lvl3234.material4.launcher

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lvl3234.material4.apps.AppInstall
import com.lvl3234.material4.apps.pick
import com.lvl3234.material4.ui.AppIconProgress
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.HoldableIcon
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4Date
import com.lvl3234.material4.ui.M4DatePicker
import com.lvl3234.material4.ui.M4FolderIcon
import com.lvl3234.material4.ui.M4IconAction
import com.lvl3234.material4.ui.M4IconButton
import com.lvl3234.material4.ui.M4Pill
import com.lvl3234.material4.ui.M4SearchField
import com.lvl3234.material4.ui.M4Sheet
import com.lvl3234.material4.ui.M4TimePicker
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.RotaryAppDockSheet
import com.lvl3234.material4.ui.m4Shape
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.delay

enum class HomeLayer { Home, Apps, Dock, Folder, Options, WidgetOptions, Widgets, Panel, Alarm, Calendar }

@Immutable
class HomeActions(
    val open: (DockAppItem) -> Unit,
    val info: (DockAppItem) -> Unit,
    val uninstall: (DockAppItem) -> Unit,
    val togglePin: (DockAppItem) -> Unit,
    val setAsHome: () -> Unit,
    val wallpaper: () -> Unit,
    /** Avisa que não cabe mais nada na tela inicial. */
    val showFull: () -> Unit,
    /** Nome sugerido para uma pasta nova com esses pacotes. */
    val nameFolder: (List<String>) -> String
)

/** O que muda a tela inicial além dos apps: aparência, avisos, desinstalações e o que vem do sistema. */
@Immutable
class HomeExtras(
    val look: HomeLook = HomeLook(),
    /** Pacotes que acabaram de sair e ainda mostram o ícone esvaziando em vermelho. */
    val leaving: Set<String> = emptySet(),
    /** Pacotes que vieram com o aparelho: não têm a opção de desinstalar. */
    val systemApps: Set<String> = emptySet(),
    /** Pacotes com notificação nova. */
    val unread: Set<String> = emptySet(),
    /** Atalhos do próprio app, lidos quando a pessoa segura o ícone. */
    val shortcuts: @Composable (DockAppItem) -> List<M4IconAction> = { emptyList() },
    val settings: () -> Unit = {},
    val createAlarm: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    val openDay: (M4Date) -> Unit = {},
    /** Conteúdo do painel de puxar para baixo. */
    val panel: @Composable () -> Unit = {}
)

/**
 * Tela inicial sobre o papel de parede: relógio, instalações em andamento, apps fixados e busca.
 * Segurar e arrastar um app organiza a tela e cria pastas. Segurar um espaço vazio mostra as opções da tela. Arrastar para cima abre a lista de apps, e para baixo, o painel de controles.
 *
 * @param apps null enquanto a lista ainda está sendo lida.
 * @param layout só com apps que estão em [apps].
 */
@Composable
fun HomeScreen(
    apps: List<DockAppItem>?,
    layout: HomeLayout,
    onLayoutChange: (HomeLayout) -> Unit,
    installs: List<AppInstall>,
    isDefault: Boolean,
    tierConfig: DeviceTierConfig,
    layer: HomeLayer,
    onLayerChange: (HomeLayer) -> Unit,
    actions: HomeActions,
    widgets: WidgetSupport,
    extras: HomeExtras = HomeExtras(),
    icon: @Composable (DockAppItem) -> Unit
) {
    val byPackage = remember(apps) { apps.orEmpty().associateBy { it.packageName } }
    val pinned = remember(layout) { layout.packages.toSet() }
    var folderId by rememberSaveable { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var widgetId by rememberSaveable { mutableIntStateOf(0) }
    val looks = actionLooks()
    val look = extras.look
    val appIcon = @Composable { app: DockAppItem -> StatefulIcon(app, extras, icon) }

    fun openFolder(folder: HomeFolder, rename: Boolean = false) {
        folderId = folder.id
        renaming = rename
        onLayerChange(HomeLayer.Folder)
    }
    val showOptions by rememberUpdatedState { onLayerChange(HomeLayer.Options) }
    val openPanel by rememberUpdatedState { onLayerChange(HomeLayer.Panel) }
    val openApps by rememberUpdatedState { onLayerChange(HomeLayer.Apps) }

    // Na tela inicial, voltar não leva a lugar nenhum.
    BackHandler { onLayerChange(HomeLayer.Home) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Scrim.copy(alpha = look.dim))
            .background(Brush.verticalGradient(0f to Scrim.copy(alpha = 0.45f), 0.35f to Color.Transparent, 0.6f to Color.Transparent, 1f to Scrim.copy(alpha = 0.6f)))
            .pointerInput(Unit) { detectTapGestures(onLongPress = { showOptions() }) }
            .pointerInput(Unit) {
                var dragged = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged < -48.dp.toPx()) openApps() else if (dragged > 48.dp.toPx()) openPanel()
                    }
                ) { _, amount -> dragged += amount }
            }
    ) {
        val iconSize = iconSize(maxWidth, look.columns, look.iconScale)
        val screenHeight = maxHeight
        // Continua à vista só atrás dos painéis de opções. Sai de cena com a lista ou o dock abertos, para nada aparecer por baixo nem ser lido em voz alta duas vezes.
        AnimatedVisibility(
            visible = layer == HomeLayer.Home || layer in BehindSheets,
            enter = fadeIn(Material4Tokens.effects()) + scaleIn(Material4Tokens.motion(), initialScale = 0.94f),
            exit = fadeOut(Material4Tokens.effects()) + scaleOut(Material4Tokens.effects(), targetScale = 0.94f)
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(
                    modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp).padding(top = 32.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (look.showClock) {
                        Clock({ onLayerChange(HomeLayer.Alarm) }, { onLayerChange(HomeLayer.Calendar) }, { onLayerChange(HomeLayer.Options) })
                    }
                    if (layout.widgets.isNotEmpty()) {
                        WidgetStack(layout.widgets, screenHeight, widgets) { widgetId = it.id; onLayerChange(HomeLayer.WidgetOptions) }
                    }
                    if (!isDefault) SetAsHome(actions.setAsHome)
                    installs.firstOrNull()?.let { Install(it) }
                    if (apps != null && layout.items.isEmpty()) {
                        Spacer(Modifier.weight(1f))
                        Text(stringResource(R.string.home_pin_hint), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    } else {
                        HomeGrid(
                            layout = layout,
                            iconSize = iconSize,
                            columns = look.columns,
                            showLabels = look.showLabels,
                            onLayoutChange = onLayoutChange,
                            newFolder = { HomeFolder(UUID.randomUUID().toString(), actions.nameFolder(it), it) },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        ) { item, size, showLabel, isDragged ->
                            when (item) {
                                is HomeApp -> byPackage[item.packageName]?.let { app ->
                                    HomeCell(
                                        app.label, size, showLabel, isDragged, { actions.open(app) },
                                        iconActions(app, looks.unpin, actions.togglePin, actions, looks, extras),
                                        moreActions = { extras.shortcuts(app) }
                                    ) { appIcon(app) }
                                }
                                is HomeFolder -> HomeCell(
                                    item.name, size, showLabel, isDragged, { openFolder(item) },
                                    folderActions(looks, { openFolder(item) }, { openFolder(item, rename = true) }) {
                                        layout.dissolve(item.id).let { if (it != null) onLayoutChange(it) else actions.showFull() }
                                    }
                                ) { FolderIcon(item, byPackage, appIcon) }
                            }
                        }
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
            AppList(apps.orEmpty(), pinned, actions, extras, appIcon)
        }

        // Guarda a última pasta para ela não sumir antes da animação de saída.
        val folder = layout.items.find { it is HomeFolder && it.id == folderId } as? HomeFolder
        var lastFolder by remember { mutableStateOf(folder) }
        if (folder != null) lastFolder = folder
        LaunchedEffect(layer, folder == null) {
            // Uma pasta com um app só deixa de existir.
            if (layer == HomeLayer.Folder && folder == null && apps != null) onLayerChange(HomeLayer.Home)
        }
        AnimatedVisibility(
            visible = layer == HomeLayer.Folder && folder != null,
            enter = fadeIn(Material4Tokens.effects()) + scaleIn(Material4Tokens.motion(), initialScale = 0.8f),
            exit = fadeOut(Material4Tokens.effects()) + scaleOut(Material4Tokens.effects(), targetScale = 0.8f)
        ) {
            lastFolder?.let { open ->
                FolderPanel(
                    folder = open,
                    iconSize = iconSize,
                    startRenaming = renaming,
                    onRename = { onLayoutChange(layout.rename(open.id, it)) },
                    onDismiss = { onLayerChange(HomeLayer.Home) }
                ) { packageName, size ->
                    byPackage[packageName]?.let { app ->
                        HomeCell(
                            app.label, size, true, false, { onLayerChange(HomeLayer.Home); actions.open(app) },
                            iconActions(app, looks.takeOut, {
                                layout.takeOut(it.packageName).let { next -> if (next != null) onLayoutChange(next) else actions.showFull() }
                            }, actions, looks, extras),
                            moreActions = { extras.shortcuts(app) }
                        ) { appIcon(app) }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = layer == HomeLayer.Widgets,
            enter = slideInVertically(Material4Tokens.motion()) { it } + fadeIn(Material4Tokens.effects()),
            exit = slideOutVertically(Material4Tokens.effects()) { it } + fadeOut(Material4Tokens.effects())
        ) {
            WidgetPicker(widgets, icon)
        }

        AnimatedVisibility(
            visible = layer == HomeLayer.Panel,
            enter = slideInVertically(Material4Tokens.motion()) { -it / 2 } + fadeIn(Material4Tokens.effects()),
            exit = slideOutVertically(Material4Tokens.effects()) { -it / 2 } + fadeOut(Material4Tokens.effects())
        ) { extras.panel() }

        val panel = layer.takeIf { it != HomeLayer.Home && it in BehindSheets }
        AnimatedContent(
            targetState = panel,
            transitionSpec = {
                (slideInVertically(Material4Tokens.motion()) { it / 2 } + fadeIn(Material4Tokens.effects())) togetherWith
                    (slideOutVertically(Material4Tokens.effects()) { it / 2 } + fadeOut(Material4Tokens.effects()))
            },
            label = "home_panel"
        ) { shown ->
            val addWidget = { onLayerChange(HomeLayer.Widgets) }
            val close = { onLayerChange(HomeLayer.Home) }
            when (shown) {
                HomeLayer.Options -> HomeOptions(addWidget, { close(); actions.wallpaper() }, { close(); extras.settings() }, close)
                HomeLayer.WidgetOptions -> layout.widgets.find { it.id == widgetId }?.let { widget ->
                    WidgetOptions(widget, widgets, { onLayoutChange(layout.resizeWidget(widget.id, it)) }, addWidget, close)
                }
                HomeLayer.Alarm -> NewAlarm({ hour, minute -> close(); extras.createAlarm(hour, minute) }, close)
                HomeLayer.Calendar -> DaySheet({ close(); extras.openDay(it) }, close)
                else -> {}
            }
        }

        RotaryAppDockSheet(
            visible = layer == HomeLayer.Dock,
            apps = remember(apps, layout) { apps.orEmpty().pick(layout.packages) },
            enteringFromBottom = true,
            tierConfig = tierConfig,
            onSelectApp = { onLayerChange(HomeLayer.Home); actions.open(it) },
            onDismiss = { onLayerChange(HomeLayer.Home) },
            actions = { iconActions(it, if (it.packageName in pinned) looks.unpin else looks.pin, actions.togglePin, actions, looks, extras) },
            icon = appIcon
        )
    }
}

private val Scrim = Material4Tokens.Surface
internal val Glass = Material4Tokens.SurfaceContainer.copy(alpha = 0.72f)

/** Ícone proporcional à coluna, para telas largas ou com zoom baixo não ficarem com ícones perdidos no espaço. */
private fun iconSize(width: Dp, columns: Int, scale: Float): Dp =
    (((width - 32.dp) / columns * 0.68f).coerceIn(40.dp, 80.dp) * scale).coerceAtMost((width - 32.dp) / columns * 0.86f)

/** Camadas com a tela inicial à vista por trás. */
private val BehindSheets = setOf(HomeLayer.Home, HomeLayer.Options, HomeLayer.WidgetOptions, HomeLayer.Alarm, HomeLayer.Calendar)

private const val LeavingMillis = 1500

/** Tempo até um app desinstalado sumir de vez, já com a mola do progresso assentada. */
internal const val LeavingTotalMillis = LeavingMillis + 400L

/** Ícone com o ponto de notificação e, depois de desinstalado, esvaziando em vermelho. */
@Composable
private fun StatefulIcon(app: DockAppItem, extras: HomeExtras, icon: @Composable (DockAppItem) -> Unit) {
    if (app.packageName in extras.leaving) {
        val gone = remember { Animatable(0f) }
        LaunchedEffect(Unit) { gone.animateTo(1f, tween(LeavingMillis, easing = LinearEasing)) }
        BoxWithConstraints { AppIconProgress(gone.value, app.label, size = maxWidth, isUninstalling = true) { icon(app) } }
        return
    }
    if (app.packageName !in extras.unread) {
        icon(app)
        return
    }
    val unread = stringResource(R.string.home_unread)
    val dot = MaterialTheme.colorScheme.primary
    Box(
        Modifier.semantics { stateDescription = unread }.drawWithContent {
            drawContent()
            val radius = size.minDimension * 0.11f
            val x = if (layoutDirection == LayoutDirection.Ltr) size.width - radius else radius
            drawCircle(Scrim, radius * 1.4f, Offset(x, radius))
            drawCircle(dot, radius, Offset(x, radius))
        },
        propagateMinConstraints = true
    ) { icon(app) }
}

@Composable
private fun NewAlarm(onCreate: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    var time by rememberSaveable { mutableIntStateOf(7 * 60) }
    M4Sheet(stringResource(R.string.home_new_alarm), onDismiss) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            M4TimePicker(time / 60, time % 60, { hour, minute -> time = hour * 60 + minute })
            M4Button(stringResource(R.string.home_alarm_create), { onCreate(time / 60, time % 60) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DaySheet(onOpen: (M4Date) -> Unit, onDismiss: () -> Unit) {
    var day by remember { mutableStateOf(M4Date.today()) }
    M4Sheet(stringResource(R.string.home_calendar), onDismiss) {
        M4DatePicker(day, { day = it })
        M4Button(stringResource(R.string.home_calendar_open), { onOpen(day) }, Modifier.fillMaxWidth())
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
private fun Clock(onTime: () -> Unit, onDate: () -> Unit, onLongClick: () -> Unit) {
    val context = LocalContext.current
    val now by produceState(Date()) {
        while (true) {
            value = Date()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(locale) { SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale) }
    val options = stringResource(R.string.home_options)
    val alarm = stringResource(R.string.home_new_alarm)
    val calendar = stringResource(R.string.home_calendar)
    Column(Modifier.padding(horizontal = 12.dp)) {
        // Segurar o espaço vazio não existe para o leitor de tela, então o relógio oferece o mesmo.
        Text(
            DateFormat.getTimeFormat(context).format(now),
            Modifier.combinedClickable(null, null, onClickLabel = alarm, onLongClickLabel = options, onLongClick = onLongClick, onClick = onTime),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp, lineHeight = 88.sp)
        )
        Text(
            date.format(now),
            Modifier.clickable(null, null, onClickLabel = calendar, onClick = onDate).padding(vertical = 4.dp),
            style = MaterialTheme.typography.titleMedium
        )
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
    pinned: Set<String>,
    actions: HomeActions,
    extras: HomeExtras,
    icon: @Composable (DockAppItem) -> Unit
) {
    val looks = actionLooks()
    var query by remember { mutableStateOf("") }
    val found = remember(apps, query) { apps.search(query) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.statusBarsPadding().imePadding().padding(top = 16.dp)) {
            Row(
                Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                M4SearchField(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(R.string.home_search),
                    modifier = Modifier.weight(1f),
                    onSearch = { found.firstOrNull()?.let(actions.open) }
                )
                M4IconButton(stringResource(R.string.home_settings), extras.settings, size = 56.dp) { Icon(painterResource(R.drawable.ic_settings), null) }
            }
            if (found.isEmpty() && query.isNotBlank()) {
                Text(stringResource(R.string.home_no_results), Modifier.padding(24.dp))
            }
            BoxWithConstraints {
                val columns = if (maxWidth < 420.dp) 4 else if (maxWidth < 840.dp) 5 else 8
                val iconSize = iconSize(maxWidth, columns, extras.look.iconScale)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = 24.dp,
                        bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(found, key = { it.packageName }) { app ->
                        HomeCell(
                            app.label, iconSize, true, false, { actions.open(app) },
                            iconActions(app, if (app.packageName in pinned) looks.unpin else looks.pin, actions.togglePin, actions, looks, extras),
                            Modifier.animateItem(), { extras.shortcuts(app) }
                        ) { icon(app) }
                    }
                }
            }
        }
    }
}

/** Um lugar da tela: ícone, nome e as opções de quando a pessoa segura. */
@Composable
private fun HomeCell(
    label: String,
    iconSize: Dp,
    showLabel: Boolean,
    isDragged: Boolean,
    onClick: () -> Unit,
    actions: List<M4IconAction>,
    modifier: Modifier = Modifier,
    moreActions: @Composable () -> List<M4IconAction> = { emptyList() },
    icon: @Composable () -> Unit
) {
    HoldableIcon(
        label = label,
        onClick = onClick,
        preview = icon,
        modifier = if (showLabel) modifier else modifier.semantics { contentDescription = label },
        actions = actions,
        moreActions = moreActions,
        isDragged = isDragged
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(iconSize), propagateMinConstraints = true) { icon() }
            if (showLabel) {
                Text(
                    text = label,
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

@Composable
private fun FolderIcon(folder: HomeFolder, apps: Map<String, DockAppItem>, icon: @Composable (DockAppItem) -> Unit) {
    M4FolderIcon(folder.packages.size) { index -> apps[folder.packages[index]]?.let { icon(it) } }
}

/** Nome e desenho de uma opção do menu. */
private class ActionLook(val label: String, @param:DrawableRes val drawable: Int)

private class ActionLooks(
    val open: ActionLook,
    val pin: ActionLook,
    val unpin: ActionLook,
    val takeOut: ActionLook,
    val info: ActionLook,
    val uninstall: ActionLook,
    val rename: ActionLook,
    val dissolve: ActionLook
)

@Composable
private fun actionLooks() = ActionLooks(
    open = ActionLook(stringResource(R.string.home_open), R.drawable.ic_open),
    pin = ActionLook(stringResource(R.string.home_pin), R.drawable.ic_pin),
    unpin = ActionLook(stringResource(R.string.home_unpin), R.drawable.ic_unpin),
    takeOut = ActionLook(stringResource(R.string.home_take_out), R.drawable.ic_take_out),
    info = ActionLook(stringResource(R.string.home_info), R.drawable.ic_info),
    uninstall = ActionLook(stringResource(R.string.home_uninstall), R.drawable.ic_uninstall),
    rename = ActionLook(stringResource(R.string.home_rename), R.drawable.ic_rename),
    dissolve = ActionLook(stringResource(R.string.home_dissolve), R.drawable.ic_take_out)
)

private fun action(look: ActionLook, destructive: Boolean = false, onClick: () -> Unit) =
    M4IconAction(look.label, { Icon(painterResource(look.drawable), null) }, destructive, onClick)

/** @param place opção que muda onde o app fica: fixar, desafixar ou tirar da pasta. */
private fun iconActions(app: DockAppItem, place: ActionLook, onPlace: (DockAppItem) -> Unit, actions: HomeActions, looks: ActionLooks, extras: HomeExtras) = listOfNotNull(
    action(looks.open) { actions.open(app) },
    action(place) { onPlace(app) },
    action(looks.info) { actions.info(app) },
    if (app.packageName in extras.systemApps) null else action(looks.uninstall, destructive = true) { actions.uninstall(app) }
)

private fun folderActions(looks: ActionLooks, onOpen: () -> Unit, onRename: () -> Unit, onDissolve: () -> Unit) = listOf(
    action(looks.open, onClick = onOpen), action(looks.rename, onClick = onRename), action(looks.dissolve, onClick = onDissolve)
)
