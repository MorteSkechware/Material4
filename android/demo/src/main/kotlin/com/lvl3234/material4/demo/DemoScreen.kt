package com.lvl3234.material4.demo

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import com.lvl3234.material4.ui.DevInspectorSheet
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.RotaryAppDockSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DemoScreen() {
    val context = LocalContext.current
    val tier = remember { DevModeController.detectDeviceTier(context) }
    val devMode by DevModeController.isEnabled.collectAsStateWithLifecycle()
    val dockOpen by DevModeController.rotaryDockOpen.collectAsStateWithLifecycle()
    var fromBottom by rememberSaveable { mutableStateOf(true) }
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
                    Switch(checked = devMode, onCheckedChange = null)
                }
            }
            Button(onClick = { openDock(true) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.demo_open_dock))
            }
            OutlinedButton(onClick = { openDock(false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.demo_open_dock_top))
            }
            if (devMode) {
                OutlinedButton(
                    onClick = { DevModeController.setInspectorSheetOpen(true) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.demo_open_inspector)) }
            }
        }

        RotaryAppDockSheet(
            visible = dockOpen,
            apps = apps,
            enteringFromBottom = fromBottom,
            lowSpecMode = tier.isLowSpec,
            maxVisibleItems = tier.maxVisibleDockItems,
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

@Composable
private fun AppIcon(app: DockAppItem) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 44.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) { loadAppIcon(context, app.packageName, sizePx) }
    }
    Box(Modifier.size(44.dp)) { icon?.let { Image(it, contentDescription = null) } }
}
