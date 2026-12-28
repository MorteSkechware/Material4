package com.lvl3234.material4.systemui

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.lvl3234.material4.functions.R
import com.lvl3234.material4.state.DevModeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DevModeTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var sync: Job? = null

    override fun onCreate() {
        super.onCreate()
        DevModeController.init(this)
    }

    override fun onStartListening() {
        super.onStartListening()
        sync?.cancel()
        sync = scope.launch { DevModeController.isEnabled.collect(::syncTileState) }
    }

    override fun onStopListening() {
        sync?.cancel()
        super.onStopListening()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        DevModeController.toggleEnabled()
        if (DevModeController.isEnabled.value) {
            DevModeController.setInspectorSheetOpen(true)
            // O inspetor é desenhado pela Activity, então ela precisa estar na frente.
            if (isLocked) unlockAndRun(::openHostApp) else openHostApp()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openHostApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun syncTileState(active: Boolean) {
        qsTile?.apply {
            state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = getString(R.string.m4_tile_label)
            if (Build.VERSION.SDK_INT >= 29) {
                subtitle = getString(if (active) R.string.m4_tile_on else R.string.m4_tile_off)
            }
            updateTile()
        }
    }
}
