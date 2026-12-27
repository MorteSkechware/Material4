package com.lvl3234.material4.demo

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
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.state.DeviceTierConfig
import com.lvl3234.material4.ui.AndroidHeadProgress
import com.lvl3234.material4.ui.DevInspectorSheet
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4ButtonStyle
import com.lvl3234.material4.ui.M4ConfirmDialog
import com.lvl3234.material4.ui.M4GhostButton
import com.lvl3234.material4.ui.M4GhostDrawer
import com.lvl3234.material4.ui.M4MessageDialog
import com.lvl3234.material4.ui.M4NotificationItem
import com.lvl3234.material4.ui.M4Switch
import com.lvl3234.material4.ui.NotificationCapsule
import com.lvl3234.material4.ui.RotaryAppDockSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DemoScreen() {
    val context = LocalContext.current
    val tier by DevModeController.tierConfig.collectAsStateWithLifecycle()
    val devMode by DevModeController.isEnabled.collectAsStateWithLifecycle()
    val dockOpen by DevModeController.rotaryDockOpen.collectAsStateWithLifecycle()
    var fromBottom by rememberSaveable { mutableStateOf(true) }
    var dismissed by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var resetDone by rememberSaveable { mutableStateOf(false) }
    val apps by produceState(emptyList<DockAppItem>()) {
        value = withContext(Dispatchers.IO) { loadInstalledApps(context) }
    }

    fun openDock(bottom: Boolean) {
        fromBottom = bottom
        DevModeController.setRotaryDockOpen(true)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .then(if (dockOpen && tier.enableBlur) Modifier.blur(12.dp) else Modifier)
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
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
            UpgradeSample(tier)
            M4Button(stringResource(R.string.demo_open_dock), { openDock(true) }, Modifier.fillMaxWidth())
            M4GhostButton(stringResource(R.string.demo_open_menu), { menuOpen = true }, Modifier.fillMaxWidth())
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
            apps = apps,
            enteringFromBottom = fromBottom,
            tierConfig = tier,
            onSelectApp = { app ->
                DevModeController.setRotaryDockOpen(false)
                context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
            },
            onDismiss = { DevModeController.setRotaryDockOpen(false) },
            icon = { AppIcon(it) }
        )
        DevInspectorSheet(tier)
    }
}

/** Upgrade simulado: o robô, a cápsula e o botão mostram o mesmo valor. */
@Composable
private fun UpgradeSample(tier: DeviceTierConfig) {
    val scope = rememberCoroutineScope()
    var isUpgrading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(0f) }
    var error by rememberSaveable { mutableStateOf(false) }

    fun startUpgrade() {
        scope.launch {
            isUpgrading = true
            progress = null
            delay(1500)
            for (step in 0..100) {
                progress = step / 100f
                delay(50)
            }
            isUpgrading = false
        }
    }

    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AndroidHeadProgress(progress ?: 0f, tier, isError = error, size = 200.dp)
            AnimatedVisibility(isUpgrading) {
                NotificationCapsule(
                    item = M4NotificationItem(
                        "upgrade", stringResource(R.string.demo_upgrade_title), stringResource(R.string.demo_upgrade_body)
                    ),
                    tierConfig = tier,
                    onOpen = {},
                    onDismiss = null,
                    isUpgrading = true,
                    upgradeProgress = progress
                )
            }
            M4Button(
                text = stringResource(R.string.demo_upgrade_start),
                onClick = ::startUpgrade,
                modifier = Modifier.fillMaxWidth(),
                loading = isUpgrading,
                progress = progress
            )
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
    val sizePx = with(LocalDensity.current) { 44.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) { loadAppIcon(context, app.packageName, sizePx) }
    }
    Box(Modifier.size(44.dp)) { icon?.let { Image(it, contentDescription = null) } }
}
