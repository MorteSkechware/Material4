package com.lvl3234.material4.launcher

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.lvl3234.material4.apps.AppIcon
import com.lvl3234.material4.apps.AppShortcut
import com.lvl3234.material4.apps.activeInstalls
import com.lvl3234.material4.apps.essentialApps
import com.lvl3234.material4.apps.installedApps
import com.lvl3234.material4.apps.isDefaultHome
import com.lvl3234.material4.apps.loadShortcuts
import com.lvl3234.material4.apps.openApp
import com.lvl3234.material4.apps.openAppInfo
import com.lvl3234.material4.apps.openShortcut
import com.lvl3234.material4.apps.requestHomeIntent
import com.lvl3234.material4.apps.sharedCategory
import com.lvl3234.material4.apps.systemApps
import com.lvl3234.material4.apps.uninstallIntent
import com.lvl3234.material4.dev.DevInspectorSheet
import com.lvl3234.material4.dev.TokenOverlay
import com.lvl3234.material4.phone.PhoneControls
import com.lvl3234.material4.phone.PhoneNotifications
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.M4IconAction
import com.lvl3234.material4.ui.Material4Theme
import com.lvl3234.material4.widgets.HostedWidget
import com.lvl3234.material4.widgets.M4WidgetHost
import com.lvl3234.material4.widgets.WidgetGroup
import com.lvl3234.material4.widgets.isReconfigurable
import com.lvl3234.material4.widgets.loadWidgetGroups
import com.lvl3234.material4.widgets.needsConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : ComponentActivity() {
    private var isDefault by mutableStateOf(true)
    private var layer by mutableStateOf(HomeLayer.Home)
    private lateinit var store: HomeStore
    private lateinit var widgetHost: M4WidgetHost

    /** Widget que ainda espera a permissão ou os ajustes. 0 é nenhum. */
    private var pendingWidget = 0
    private val bindWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) configureOrPlace(pendingWidget) else cancelWidget()
    }
    private lateinit var controls: PhoneControls
    private var notificationsAllowed by mutableStateOf(false)

    /** Apps com a desinstalação pedida. Continuam na tela até ela acabar ou ser cancelada. */
    private val uninstalling = mutableStateMapOf<String, DockAppItem>()
    private var leaving by mutableStateOf(emptySet<String>())
    private var askedToUninstall: String? = null
    private val uninstall = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { finishUninstall(it.resultCode == RESULT_OK) }
    private val askHome = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = isDefaultHome() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DevModeController.init(this)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        store = HomeStore(this) { essentialApps(this) }
        widgetHost = M4WidgetHost(this)
        controls = PhoneControls(this)
        val looks = LookStore(this)
        val system = systemActions()
        pendingWidget = savedInstanceState?.getInt(PENDING_WIDGET) ?: 0
        if (pendingWidget == 0) widgetHost.deleteUnused(store.layout.value.widgets.mapTo(HashSet()) { it.id })
        setContent {
            val tier by DevModeController.tierConfig.collectAsStateWithLifecycle()
            // null enquanto a primeira leitura não termina, para não mostrar "vazio" por engano.
            val installed by remember { installedApps(this) }.collectAsStateWithLifecycle(null)
            val apps = remember(installed, uninstalling.toMap()) {
                val missing = uninstalling.values.filter { app -> installed.orEmpty().none { it.packageName == app.packageName } }
                if (missing.isEmpty()) installed else (installed.orEmpty() + missing).sortedBy { it.label.lowercase() }
            }
            val systemApps by produceState(emptySet<String>(), installed) {
                value = withContext(Dispatchers.IO) { systemApps(this@HomeActivity, installed.orEmpty().map { it.packageName }) }
            }
            val look by looks.look.collectAsStateWithLifecycle()
            val phone by controls.state.collectAsStateWithLifecycle()
            val notifications by PhoneNotifications.items.collectAsStateWithLifecycle()
            val unread = remember(notifications, look.showDots) {
                if (look.showDots) notifications.filter { it.isClearable }.mapTo(HashSet()) { it.packageName } else emptySet()
            }
            // Virar a tela inicial padrão libera o progresso das instalações, por isso a leitura recomeça.
            val installs by remember(isDefault) { activeInstalls(this) }.collectAsStateWithLifecycle(emptyList())
            val saved by store.layout.collectAsStateWithLifecycle()
            // O que foi desinstalado sai da tela, e de vez na próxima mudança que a pessoa fizer.
            val layout = remember(apps, saved) {
                val present = apps.orEmpty().mapTo(HashSet()) { it.packageName }
                saved.filterPackages { it in present }.filterWidgets { widgetHost.info(it) != null }
            }
            Material4Theme(tier, look.accent.color) {
                val icon = @Composable { app: DockAppItem -> AppIcon(app, corner = look.form.corner) }
                HomeScreen(
                    apps = apps,
                    layout = layout,
                    onLayoutChange = store::save,
                    installs = installs,
                    isDefault = isDefault,
                    tierConfig = tier,
                    layer = layer,
                    onLayerChange = { layer = it },
                    actions = HomeActions(
                        open = { safely { openApp(it) } },
                        info = { safely { openAppInfo(it) } },
                        uninstall = ::askUninstall,
                        togglePin = { app ->
                            val next = if (app.packageName in layout.packages) layout.remove(app.packageName) else layout.add(app.packageName)
                            if (next != null) store.save(next) else toast(R.string.home_full)
                        },
                        setAsHome = { safely { askHome.launch(requestHomeIntent()) } },
                        wallpaper = ::pickWallpaper,
                        showFull = { toast(R.string.home_full) },
                        nameFolder = { sharedCategory(this, it) ?: getString(R.string.home_folder) }
                    ),
                    widgets = remember(apps) { widgetSupport(apps) },
                    extras = HomeExtras(
                        look = look,
                        leaving = leaving,
                        systemApps = systemApps,
                        unread = unread,
                        shortcuts = { shortcutsOf(it) },
                        settings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                        createAlarm = ::createAlarm,
                        openDay = { day -> safely { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/${day.toMillis()}"))) } },
                        panel = {
                            QuickPanel(
                                phone, controls, notifications, notificationsAllowed, tier, system,
                                onSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                                onDismiss = { layer = HomeLayer.Home },
                                onOpen = { if (PhoneNotifications.open(this, it.key)) layer = HomeLayer.Home else showFailed() },
                                onDismissNotification = PhoneNotifications::dismiss,
                                onClear = PhoneNotifications::dismissAll
                            ) { name ->
                                // Serviços sem ícone na lista de apps não podem ser lidos daqui.
                                val app = apps.orEmpty().find { it.packageName == name }
                                if (app != null) icon(app) else Icon(painterResource(R.drawable.ic_bell), null)
                            }
                        }
                    ),
                    icon = icon
                )
                TokenOverlay()
                DevInspectorSheet(tier)
            }
        }
    }

    /** Atalhos do app, lidos quando o cartão dele abre. */
    @Composable
    private fun shortcutsOf(app: DockAppItem): List<M4IconAction> {
        val shortcuts by produceState(emptyList<AppShortcut>(), app.packageName) {
            value = withContext(Dispatchers.IO) { loadShortcuts(this@HomeActivity, app.packageName) }
        }
        return shortcuts.map { shortcut ->
            M4IconAction(shortcut.label, { shortcut.icon?.let { Image(it, null) } }) { safely { openShortcut(shortcut) } }
        }
    }

    private fun askUninstall(app: DockAppItem) {
        // Um pedido de cada vez: a confirmação do Android cobre a tela até a resposta.
        if (askedToUninstall != null) return
        askedToUninstall = app.packageName
        uninstalling[app.packageName] = app
        if (!safely { uninstall.launch(uninstallIntent(app)) }) finishUninstall(false)
    }

    private fun finishUninstall(confirmed: Boolean) {
        val name = askedToUninstall ?: return
        askedToUninstall = null
        // Alguns aparelhos devolvem "cancelado" mesmo depois de remover, então vale o que está instalado.
        val isGone = runCatching { packageManager.getApplicationInfo(name, 0) }.isFailure
        if (!confirmed && !isGone) {
            uninstalling.remove(name)
            return
        }
        leaving += name
        lifecycleScope.launch {
            delay(LeavingTotalMillis)
            uninstalling.remove(name)
            leaving -= name
        }
    }

    private fun createAlarm(hour: Int, minute: Int) {
        val alarm = Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, hour).putExtra(AlarmClock.EXTRA_MINUTES, minute)
        safely { startActivity(alarm) }
    }

    private fun widgetSupport(apps: List<DockAppItem>?) = WidgetSupport(
        view = { id, onLongClick -> HostedWidget(widgetHost, id, onLongClick) },
        label = { widgetHost.info(it)?.loadLabel(packageManager).orEmpty() },
        groups = {
            produceState<List<WidgetGroup>?>(null, apps) {
                if (apps != null) value = withContext(Dispatchers.IO) { loadWidgetGroups(this@HomeActivity, apps) }
            }.value
        },
        add = ::addWidget,
        remove = { id ->
            widgetHost.deleteAppWidgetId(id)
            store.save(store.layout.value.filterWidgets { it != id })
        },
        configure = { id -> widgetHost.info(id)?.takeIf { it.isReconfigurable }?.let { { openWidgetSettings(id, REQUEST_RECONFIGURE) } } }
    )

    private fun addWidget(provider: AppWidgetProviderInfo) {
        layer = HomeLayer.Home
        if (pendingWidget != 0) cancelWidget()
        val id = widgetHost.allocateAppWidgetId()
        pendingWidget = id
        if (AppWidgetManager.getInstance(this).bindAppWidgetIdIfAllowed(id, provider.provider)) {
            configureOrPlace(id)
        } else {
            // O Android pergunta uma vez se esta tela inicial pode mostrar widgets.
            val ask = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            if (!safely { bindWidget.launch(ask) }) cancelWidget()
        }
    }

    private fun configureOrPlace(id: Int) {
        val info = widgetHost.info(id)
        when {
            info == null -> cancelWidget()
            info.needsConfiguration -> if (!openWidgetSettings(id, REQUEST_CONFIGURE)) cancelWidget()
            else -> placeWidget(id, info)
        }
    }

    private fun placeWidget(id: Int, info: AppWidgetProviderInfo) {
        pendingWidget = 0
        val density = resources.displayMetrics.density
        val size = WidgetSize.fitting((info.minHeight / density).dp, resources.configuration.screenHeightDp.dp)
        store.save(store.layout.value.let { it.copy(widgets = it.widgets + HomeWidget(id, size)) })
    }

    private fun cancelWidget() {
        if (pendingWidget != 0) widgetHost.deleteAppWidgetId(pendingWidget)
        pendingWidget = 0
    }

    /** A tela de ajustes pode ser fechada a outros apps. Só o sistema consegue abri-la, e o resultado chega em [onActivityResult]. */
    private fun openWidgetSettings(id: Int, request: Int): Boolean =
        safely { widgetHost.startAppWidgetConfigureActivityForResult(this, id, 0, request, null) }

    @Deprecated("Único caminho para o resultado de startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CONFIGURE || pendingWidget == 0) return
        val info = widgetHost.info(pendingWidget)
        if (resultCode == RESULT_OK && info != null) placeWidget(pendingWidget, info) else cancelWidget()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(PENDING_WIDGET, pendingWidget)
    }

    override fun onStart() {
        super.onStart()
        controls.start()
        // Um widget com conteúdo grande demais pode falhar aqui. Os outros continuam funcionando.
        runCatching { widgetHost.startListening() }
    }

    override fun onStop() {
        super.onStop()
        controls.stop()
        runCatching { widgetHost.stopListening() }
    }

    override fun onResume() {
        super.onResume()
        isDefault = isDefaultHome()
        controls.refresh()
        notificationsAllowed = PhoneNotifications.isAllowed(this)
    }

    /** O botão Início, com a tela já aberta, fecha a lista, a pasta e o dock. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        layer = HomeLayer.Home
    }

    /** O app pode ter sido removido ou desativado entre desenhar o ícone e o toque. */
    private fun safely(action: () -> Unit): Boolean = runCatching(action).onFailure { toast(R.string.home_failed) }.isSuccess

    private fun toast(@StringRes text: Int) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private companion object {
        const val PENDING_WIDGET = "pending_widget"
        const val REQUEST_CONFIGURE = 41
        const val REQUEST_RECONFIGURE = 42
    }
}
