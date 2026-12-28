package com.lvl3234.material4.launcher

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lvl3234.material4.apps.isDefaultHome
import com.lvl3234.material4.apps.openAppInfo
import com.lvl3234.material4.apps.requestHomeIntent
import com.lvl3234.material4.phone.DeviceInfo
import com.lvl3234.material4.phone.PhoneControls
import com.lvl3234.material4.phone.PhoneNotifications
import com.lvl3234.material4.phone.requestNotificationAccess
import com.lvl3234.material4.phone.requestSilenceAccess
import com.lvl3234.material4.phone.requestWriteSettings
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.Material4Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsActivity : ComponentActivity() {
    private lateinit var controls: PhoneControls
    private var isDefault by mutableStateOf(false)
    private var notificationsAllowed by mutableStateOf(false)
    private val askHome = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = isDefaultHome() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        controls = PhoneControls(this)
        val looks = LookStore(this)
        val system = systemActions()
        setContent {
            val look by looks.look.collectAsStateWithLifecycle()
            val phone by controls.state.collectAsStateWithLifecycle()
            val device by produceState<DeviceInfo?>(null) { value = withContext(Dispatchers.IO) { DeviceInfo.read(this@SettingsActivity) } }
            var page by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
            Material4Theme(accent = look.accent.color) {
                SettingsScreen(
                    page = page,
                    onPage = { page = it },
                    onClose = ::finish,
                    look = look,
                    onLook = looks::save,
                    phone = phone,
                    controls = controls,
                    device = device,
                    isDefault = isDefault,
                    notificationsAllowed = notificationsAllowed,
                    system = system,
                    setAsHome = { runCatching { askHome.launch(requestHomeIntent()) }.onFailure { showFailed() } },
                    wallpaper = ::pickWallpaper
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        controls.start()
    }

    override fun onStop() {
        super.onStop()
        controls.stop()
    }

    // As permissões são dadas em telas do Android, então o estado é lido de novo na volta.
    override fun onResume() {
        super.onResume()
        controls.refresh()
        isDefault = isDefaultHome()
        notificationsAllowed = PhoneNotifications.isAllowed(this)
    }
}

/** Páginas do Android abertas pela tela inicial e pelos Ajustes. */
internal fun Activity.systemActions() = SystemActions(
    open = { if (!it.open(this)) showFailed() },
    allowWrite = { if (!requestWriteSettings()) showFailed() },
    allowSilence = { if (!requestSilenceAccess()) showFailed() },
    allowNotifications = { if (!requestNotificationAccess(ComponentName(this, HomeNotificationService::class.java))) showFailed() },
    appInfo = { runCatching { openAppInfo(DockAppItem(packageName, "")) }.onFailure { showFailed() } }
)

internal fun Activity.pickWallpaper() {
    runCatching { startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), null)) }.onFailure { showFailed() }
}

internal fun Activity.showFailed() = Toast.makeText(this, R.string.home_failed, Toast.LENGTH_SHORT).show()
