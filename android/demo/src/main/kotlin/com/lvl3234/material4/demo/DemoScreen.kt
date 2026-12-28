package com.lvl3234.material4.demo

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lvl3234.material4.apps.loadAppIcon
import com.lvl3234.material4.apps.loadInstalledApps
import com.lvl3234.material4.apps.openApp
import com.lvl3234.material4.apps.openAppInfo
import com.lvl3234.material4.apps.pick
import com.lvl3234.material4.dev.DevInspectorSheet
import com.lvl3234.material4.dev.TokenOverlay
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.ui.AndroidHeadProgress
import com.lvl3234.material4.ui.AppIconProgress
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.HoldableIcon
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4ButtonStyle
import com.lvl3234.material4.ui.M4ConfirmDialog
import com.lvl3234.material4.ui.M4FabMenu
import com.lvl3234.material4.ui.M4GhostButton
import com.lvl3234.material4.ui.M4GhostDrawer
import com.lvl3234.material4.ui.M4IconAction
import com.lvl3234.material4.ui.M4MessageDialog
import com.lvl3234.material4.ui.M4NavigationBar
import com.lvl3234.material4.ui.M4NotificationItem
import com.lvl3234.material4.ui.M4Switch
import com.lvl3234.material4.ui.NotificationCapsule
import com.lvl3234.material4.ui.ProgressCaption
import com.lvl3234.material4.ui.RotaryAppDockSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DemoScreen() {
    val context = LocalContext.current
    val tier by DevModeController.tierConfig.collectAsStateWithLifecycle()
    val devMode by DevModeController.isEnabled.collectAsStateWithLifecycle()
    val dockOpen by DevModeController.rotaryDockOpen.collectAsStateWithLifecycle()
    val dockPackages by DevModeController.dockPackages.collectAsStateWithLifecycle()
    val capsuleMessage by DevModeController.capsuleMessage.collectAsStateWithLifecycle()
    var fromBottom by rememberSaveable { mutableStateOf(true) }
    var dismissed by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var resetDone by rememberSaveable { mutableStateOf(false) }
    val apps by produceState(emptyList<DockAppItem>()) {
        value = withContext(Dispatchers.IO) { loadInstalledApps(context) }
    }

    val openLabel = stringResource(R.string.demo_icon_open)
    val infoLabel = stringResource(R.string.demo_icon_info)

    val scrolls = List(2) { rememberScrollState() }
    var screen by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<Job?>(null) }
    val tools = toolItems()

    fun showMessage(text: String) {
        message?.cancel()
        message = scope.launch {
            DevModeController.showCapsule(text)
            delay(2000)
            DevModeController.showCapsule(null)
        }
    }

    fun openDock(bottom: Boolean) {
        fromBottom = bottom
        DevModeController.setRotaryDockOpen(true)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .then(if (dockOpen && tier.enableBlur) Modifier.blur(12.dp) else Modifier)
                .verticalScroll(scrolls[screen])
                .safeDrawingPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
            if (screen == 0) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.toggleable(
                        devMode, role = Role.Switch, onValueChange = DevModeController::setEnabled
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.demo_dev_mode), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.demo_dev_mode_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        M4Switch(checked = devMode, onCheckedChange = null)
                    }
                }
                demoNotifications().forEach { item ->
                    AnimatedVisibility(item.id !in dismissed && (devMode || !item.isDevAlert)) {
                        NotificationCapsule(
                            item = item,
                            tierConfig = tier,
                            onOpen = { if (it.isDevAlert) DevModeController.setInspectorSheetOpen(true) else openDock(true) },
                            onDismiss = { dismissed = dismissed + it }
                        )
                    }
                }
                UpgradeSample(tier, apps.take(4))
                M4Button(stringResource(R.string.demo_open_dock), { openDock(true) }, Modifier.fillMaxWidth())
                M4GhostButton(stringResource(R.string.demo_open_menu), { menuOpen = true }, Modifier.fillMaxWidth())
            } else {
                Gallery(onMessage = ::showMessage)
            }
            // Espaço para a barra e o botão flutuante não cobrirem o fim da tela.
            Spacer(Modifier.height(if (screen == 0) 88.dp else 168.dp))
        }

        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NotificationCapsule(capsuleMessage)
            Spacer(Modifier.weight(1f))
            TokenOverlay()
        }

        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.End) {
            if (screen == 1) {
                M4FabMenu(
                    label = stringResource(R.string.gallery_create),
                    items = tools,
                    onSelect = { showMessage(tools[it].label) },
                    modifier = Modifier.padding(20.dp)
                )
            }
            M4NavigationBar(screenItems(), screen, { screen = it })
        }

        M4GhostDrawer(visible = menuOpen, onDismissRequest = { menuOpen = false }) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            M4GhostButton(
                text = stringResource(R.string.demo_open_dock_top),
                onClick = { menuOpen = false; openDock(false) },
                modifier = Modifier.fillMaxWidth()
            )
            if (devMode) {
                M4GhostButton(
                    text = stringResource(R.string.demo_open_inspector),
                    onClick = { menuOpen = false; DevModeController.setInspectorSheetOpen(true) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            M4Button(
                text = stringResource(R.string.demo_reset),
                onClick = { menuOpen = false; confirmReset = true },
                modifier = Modifier.fillMaxWidth(),
                style = M4ButtonStyle.Text
            )
        }
        M4ConfirmDialog(
            visible = confirmReset,
            title = stringResource(R.string.demo_reset_title),
            message = stringResource(R.string.demo_reset_message),
            confirmText = stringResource(R.string.demo_reset_confirm),
            destructive = true,
            onConfirm = {
                confirmReset = false
                dismissed = emptyList()
                DevModeController.setEnabled(false)
                resetDone = true
            },
            onDismiss = { confirmReset = false }
        )
        M4MessageDialog(
            visible = resetDone,
            title = stringResource(R.string.demo_reset_done_title),
            message = stringResource(R.string.demo_reset_done_message),
            onDismiss = { resetDone = false }
        )

        RotaryAppDockSheet(
            visible = dockOpen,
            apps = remember(apps, dockPackages) { apps.pick(dockPackages) },
            enteringFromBottom = fromBottom,
            tierConfig = tier,
            onSelectApp = { app ->
                DevModeController.setRotaryDockOpen(false)
                context.openApp(app)
            },
            onDismiss = { DevModeController.setRotaryDockOpen(false) },
            actions = { iconActions(context, it, openLabel, infoLabel) },
            icon = { AppIcon(it) }
        )
        DevInspectorSheet(tier)
    }
}

/** Upgrade e desinstalação simulados: o robô e os ícones mostram o mesmo valor. */
@Composable
private fun UpgradeSample(tier: DeviceTierConfig, apps: List<DockAppItem>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val upgrade by DevModeController.upgrade.collectAsStateWithLifecycle()
    val (isUpgrading, progress, isUninstalling) = upgrade
    val upgradeDone = stringResource(R.string.demo_upgrade_done)
    val uninstallDone = stringResource(R.string.demo_uninstall_done)
    var error by rememberSaveable { mutableStateOf(false) }
    var running by remember { mutableStateOf<Job?>(null) }

    fun simulate(start: () -> Unit, doneMessage: String) {
        val previous = running
        running = scope.launch {
            previous?.cancelAndJoin()
            try {
                start()
                delay(1500)
                for (step in 0..100) {
                    DevModeController.setUpgradeProgress(step / 100f)
                    delay(50)
                }
                DevModeController.finishUpgrade()
                DevModeController.showCapsule(doneMessage)
                delay(3000)
            } finally {
                // Também ao girar a tela, que cancela a simulação: o estado é do app inteiro.
                DevModeController.finishUpgrade()
                DevModeController.showCapsule(null)
            }
        }
    }

    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AndroidHeadProgress(progress ?: 0f, tier, isError = error, size = 200.dp, isUninstalling = isUninstalling)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                apps.forEach { app ->
                    HoldableIcon(
                        label = app.label,
                        onClick = { context.openApp(app) },
                        preview = { AppIcon(app) },
                        actions = iconActions(
                            context, app, stringResource(R.string.demo_icon_open), stringResource(R.string.demo_icon_info)
                        )
                    ) {
                        AppIconProgress(progress, app.label, size = 60.dp, isUninstalling = isUninstalling) { AppIcon(app) }
                    }
                }
            }
            AnimatedVisibility(isUpgrading || isUninstalling) {
                ProgressCaption(
                    title = stringResource(if (isUninstalling) R.string.demo_uninstall_title else R.string.demo_upgrade_title),
                    body = stringResource(if (isUninstalling) R.string.demo_uninstall_body else R.string.demo_upgrade_body)
                )
            }
            // Durante o processo, o robô e os ícones já mostram o progresso.
            AnimatedVisibility(!isUpgrading && !isUninstalling) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    M4Button(
                        text = stringResource(R.string.demo_upgrade_start),
                        onClick = { simulate(DevModeController::startUpgrade, upgradeDone) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    M4Button(
                        text = stringResource(R.string.demo_uninstall_start),
                        onClick = { simulate(DevModeController::startUninstall, uninstallDone) },
                        modifier = Modifier.fillMaxWidth(),
                        destructive = true
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(error, role = Role.Switch, onValueChange = { error = it }),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.demo_progress_error))
                M4Switch(checked = error, onCheckedChange = null)
            }
        }
    }
}

private fun iconActions(context: Context, app: DockAppItem, open: String, info: String) = listOf(
    M4IconAction(open) { context.openApp(app) },
    M4IconAction(info) { context.openAppInfo(app) }
)

@Composable
private fun demoNotifications() = listOf(
    M4NotificationItem("dock", stringResource(R.string.demo_notice_title), stringResource(R.string.demo_notice_body)),
    M4NotificationItem(
        "dev", stringResource(R.string.demo_dev_notice_title), stringResource(R.string.demo_dev_notice_body),
        isDevAlert = true
    )
)

@Composable
private fun AppIcon(app: DockAppItem) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 64.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) { loadAppIcon(context, app.packageName, sizePx) }
    }
    Box(Modifier.size(44.dp)) { icon?.let { Image(it, contentDescription = null) } }
}
