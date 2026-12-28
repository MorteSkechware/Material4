package com.lvl3234.material4.launcher

import android.service.quicksettings.Tile
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.phone.PhoneControls
import com.lvl3234.material4.phone.PhoneNotification
import com.lvl3234.material4.phone.PhoneState
import com.lvl3234.material4.phone.PhoneVolume
import com.lvl3234.material4.phone.RingerMode
import com.lvl3234.material4.phone.SystemPage
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4ButtonStyle
import com.lvl3234.material4.ui.M4IconButton
import com.lvl3234.material4.ui.M4NotificationItem
import com.lvl3234.material4.ui.M4Slider
import com.lvl3234.material4.ui.M4Tile
import com.lvl3234.material4.ui.NotificationCapsule
import com.lvl3234.material4.ui.m4Shape
import kotlin.math.roundToInt

/** O que os controles fazem quando o Android exige uma permissão ou não deixa um app mudar algo. */
@Immutable
class SystemActions(
    val open: (SystemPage) -> Unit,
    val allowWrite: () -> Unit,
    val allowSilence: () -> Unit,
    val allowNotifications: () -> Unit,
    /** Informações do próprio app, onde se liberam as configurações restritas. */
    val appInfo: () -> Unit
)

/** Liga ou desliga pelo app; sem conseguir, leva à página do Android que consegue. */
internal fun toggleDoNotDisturb(controls: PhoneControls, system: SystemActions) {
    val phone = controls.state.value
    when {
        !phone.canSilence -> system.allowSilence()
        !controls.setDoNotDisturb(!phone.doNotDisturb) -> system.open(SystemPage.DoNotDisturb)
    }
}

/** Painel de puxar para baixo: controles, brilho, volume e notificações, sobre o papel de parede. */
@Composable
fun QuickPanel(
    phone: PhoneState,
    controls: PhoneControls,
    notifications: List<PhoneNotification>,
    notificationsAllowed: Boolean,
    tierConfig: DeviceTierConfig,
    system: SystemActions,
    onSettings: () -> Unit,
    onDismiss: () -> Unit,
    onOpen: (PhoneNotification) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClear: () -> Unit,
    icon: @Composable (packageName: String) -> Unit
) {
    Surface(
        Modifier
            .fillMaxSize()
            .clickable(null, indication = null, onClickLabel = stringResource(R.string.home_close), onClick = onDismiss),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.panel_title), Modifier.weight(1f).padding(start = 8.dp).semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall
                        )
                        M4IconButton(stringResource(R.string.settings_title), onSettings) { Icon(painterResource(R.drawable.ic_settings), null) }
                    }
                }
                item { Tiles(phone, controls, system) }
                item {
                    if (phone.canWrite) {
                        M4Slider(stringResource(R.string.set_brightness), phone.brightness, { controls.setBrightness(it) })
                    } else {
                        M4Button(
                            stringResource(R.string.panel_allow_brightness), system.allowWrite, Modifier.fillMaxWidth(), style = M4ButtonStyle.Secondary
                        )
                    }
                }
                item {
                    M4Slider(
                        stringResource(R.string.set_volume_media), phone.volumes[PhoneVolume.Media] ?: 0f, { controls.setVolume(PhoneVolume.Media, it) }
                    )
                }
                item {
                    Row(Modifier.heightIn(min = 48.dp).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.panel_notifications), Modifier.weight(1f).padding(start = 8.dp).semantics { heading() },
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (notifications.any { it.isClearable }) {
                            M4Button(stringResource(R.string.panel_clear), onClear, style = M4ButtonStyle.Text)
                        }
                    }
                }
                when {
                    !notificationsAllowed -> item { NotificationAccess(system) }
                    notifications.isEmpty() -> item { Text(stringResource(R.string.panel_empty), Modifier.padding(8.dp)) }
                    else -> items(notifications, key = { it.key }) { item ->
                        NotificationCapsule(
                            item = M4NotificationItem(item.key, item.title, item.body),
                            tierConfig = tierConfig,
                            onOpen = { onOpen(item) },
                            onDismiss = if (item.isClearable) onDismissNotification else null,
                            modifier = Modifier.animateItem()
                        ) { icon(item.packageName) }
                    }
                }
            }
        }
    }
}

/** Explica o acesso às notificações, com o caminho para quando o Android bloqueia apps instalados fora da loja. */
@Composable
internal fun NotificationAccess(system: SystemActions) {
    Surface(shape = m4Shape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.notifications_why))
            M4Button(stringResource(R.string.notifications_allow), system.allowNotifications, Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.notifications_restricted),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium
            )
            M4Button(stringResource(R.string.notifications_app_info), system.appInfo, Modifier.fillMaxWidth(), style = M4ButtonStyle.Secondary)
        }
    }
}

private class Tile(@param:StringRes val label: Int, val icon: Int, val active: Boolean, val body: String? = null, val onClick: () -> Unit)

@Composable
private fun Tiles(phone: PhoneState, controls: PhoneControls, system: SystemActions) {
    val nextRinger = RingerMode.entries[(phone.ringer.ordinal + 1) % RingerMode.entries.size]
    val tiles = listOfNotNull(
        Tile(R.string.set_wifi, R.drawable.ic_wifi, phone.wifi) { system.open(SystemPage.Internet) },
        phone.bluetooth?.let { on -> Tile(R.string.set_bluetooth, R.drawable.ic_bluetooth, on) { system.open(SystemPage.Bluetooth) } },
        Tile(R.string.set_dnd, R.drawable.ic_moon, phone.doNotDisturb) { toggleDoNotDisturb(controls, system) },
        if (phone.hasTorch) Tile(R.string.set_torch, R.drawable.ic_torch, phone.torch) { controls.setTorch(!phone.torch) } else null,
        Tile(R.string.set_rotate, R.drawable.ic_rotate, phone.autoRotate) {
            if (phone.canWrite) controls.setAutoRotate(!phone.autoRotate) else system.allowWrite()
        },
        Tile(R.string.set_ringer, R.drawable.ic_volume, phone.ringer == RingerMode.Sound, stringResource(ringerLabel(phone.ringer))) {
            // O silencioso precisa de permissão. Sem ela, o botão alterna só entre som e vibrar.
            controls.setRinger(if (nextRinger == RingerMode.Silent && !phone.canSilence) RingerMode.Sound else nextRinger)
        },
        Tile(R.string.set_airplane, R.drawable.ic_airplane, phone.airplane) { system.open(SystemPage.Airplane) },
        Tile(
            R.string.page_battery, R.drawable.ic_battery, phone.charging,
            stringResource(if (phone.charging) R.string.battery_charging else R.string.battery_level, (phone.batteryLevel * 100).roundToInt())
        ) { system.open(SystemPage.Battery) }
    )
    BoxWithConstraints {
        val columns = if (maxWidth < 560.dp) 2 else 4
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tile ->
                        M4Tile(
                            stringResource(tile.label), tile.body ?: stringResource(if (tile.active) R.string.set_on else R.string.set_off),
                            tile.active, tile.onClick, Modifier.weight(1f)
                        ) { Icon(painterResource(tile.icon), null) }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@StringRes
internal fun ringerLabel(mode: RingerMode): Int = when (mode) {
    RingerMode.Sound -> R.string.ringer_sound
    RingerMode.Vibrate -> R.string.ringer_vibrate
    RingerMode.Silent -> R.string.ringer_silent
}
