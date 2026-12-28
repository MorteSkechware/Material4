package com.lvl3234.material4.launcher

import android.app.Notification
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.phone.DeviceInfo
import com.lvl3234.material4.phone.PhoneControls
import com.lvl3234.material4.phone.PhoneState
import com.lvl3234.material4.phone.PhoneVolume
import com.lvl3234.material4.phone.RingerMode
import com.lvl3234.material4.phone.SystemPage
import com.lvl3234.material4.ui.M4Button
import com.lvl3234.material4.ui.M4ButtonGroup
import com.lvl3234.material4.ui.M4ChoiceChips
import com.lvl3234.material4.ui.M4ColorChoice
import com.lvl3234.material4.ui.M4Gauge
import com.lvl3234.material4.ui.M4ListRow
import com.lvl3234.material4.ui.M4Pill
import com.lvl3234.material4.ui.M4SearchField
import com.lvl3234.material4.ui.M4SegmentedList
import com.lvl3234.material4.ui.M4Slider
import com.lvl3234.material4.ui.M4Switch
import com.lvl3234.material4.ui.M4TopBar
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.m4Shape
import kotlin.math.roundToInt

/** Linha que abre uma página do Android. */
internal class SystemLink(@param:StringRes val title: Int, val page: SystemPage)

/**
 * Páginas dos Ajustes.
 *
 * @param controls nomes do que se muda na própria página, para a busca encontrar.
 * @param links o que o Android só deixa mudar nas páginas dele.
 */
enum class SettingsPage(
    @param:StringRes internal val title: Int,
    @param:StringRes internal val body: Int,
    @param:DrawableRes internal val icon: Int,
    internal val controls: List<Int> = emptyList(),
    internal val links: List<SystemLink> = emptyList()
) {
    Look(
        R.string.page_look, R.string.page_look_body, R.drawable.ic_palette,
        listOf(
            R.string.look_accent, R.string.look_columns, R.string.look_icon_size, R.string.look_form,
            R.string.look_labels, R.string.look_dots, R.string.look_clock, R.string.look_dim, R.string.home_wallpaper
        )
    ),
    Connections(
        R.string.page_connections, R.string.page_connections_body, R.drawable.ic_wifi,
        links = listOf(
            SystemLink(R.string.set_wifi, SystemPage.WifiList), SystemLink(R.string.set_bluetooth, SystemPage.Bluetooth),
            SystemLink(R.string.set_airplane, SystemPage.Airplane), SystemLink(R.string.link_mobile, SystemPage.MobileNetwork),
            SystemLink(R.string.link_data, SystemPage.DataUsage), SystemLink(R.string.link_nfc, SystemPage.Nfc),
            SystemLink(R.string.link_vpn, SystemPage.Vpn), SystemLink(R.string.link_cast, SystemPage.Cast)
        )
    ),
    Display(
        R.string.page_display, R.string.page_display_body, R.drawable.ic_sun,
        listOf(R.string.set_brightness, R.string.set_auto_brightness, R.string.set_rotate, R.string.set_timeout),
        listOf(SystemLink(R.string.link_night, SystemPage.NightLight), SystemLink(R.string.link_display, SystemPage.Display))
    ),
    Sound(
        R.string.page_sound, R.string.page_sound_body, R.drawable.ic_volume,
        listOf(
            R.string.set_volume_media, R.string.set_volume_ring, R.string.set_volume_notification, R.string.set_volume_alarm,
            R.string.set_ringer, R.string.set_dnd, R.string.set_touch_sounds
        ),
        listOf(SystemLink(R.string.link_dnd, SystemPage.DoNotDisturb), SystemLink(R.string.link_sound, SystemPage.Sound))
    ),
    Notifications(
        R.string.page_notifications, R.string.page_notifications_body, R.drawable.ic_bell,
        links = listOf(SystemLink(R.string.link_notifications, SystemPage.Notifications))
    ),
    Battery(
        R.string.page_battery, R.string.page_battery_body, R.drawable.ic_battery,
        links = listOf(SystemLink(R.string.link_battery, SystemPage.Battery), SystemLink(R.string.link_saver, SystemPage.BatterySaver))
    ),
    Storage(
        R.string.page_storage, R.string.page_storage_body, R.drawable.ic_storage,
        links = listOf(SystemLink(R.string.link_storage, SystemPage.Storage))
    ),
    Apps(
        R.string.page_apps, R.string.page_apps_body, R.drawable.ic_apps, listOf(R.string.set_home),
        listOf(SystemLink(R.string.link_apps, SystemPage.Apps), SystemLink(R.string.link_default_apps, SystemPage.DefaultApps))
    ),
    Security(
        R.string.page_security, R.string.page_security_body, R.drawable.ic_shield,
        links = listOf(
            SystemLink(R.string.link_security, SystemPage.Security), SystemLink(R.string.link_privacy, SystemPage.Privacy),
            SystemLink(R.string.link_location, SystemPage.Location), SystemLink(R.string.link_accounts, SystemPage.Accounts)
        )
    ),
    System(
        R.string.page_system, R.string.page_system_body, R.drawable.ic_system,
        links = listOf(
            SystemLink(R.string.link_accessibility, SystemPage.Accessibility), SystemLink(R.string.link_language, SystemPage.Language),
            SystemLink(R.string.link_keyboard, SystemPage.Keyboard), SystemLink(R.string.link_date, SystemPage.DateTime),
            SystemLink(R.string.link_update, SystemPage.Update), SystemLink(R.string.link_developer, SystemPage.Developer),
            SystemLink(R.string.link_all, SystemPage.Settings)
        )
    ),
    Permissions(R.string.page_permissions, R.string.page_permissions_body, R.drawable.ic_key),
    About(
        R.string.page_about, R.string.page_about_body, R.drawable.ic_phone,
        links = listOf(SystemLink(R.string.link_about, SystemPage.About))
    )
}

/**
 * Ajustes do Material 4: a aparência da tela inicial, o que o Android deixa um app mudar no aparelho e atalhos para o resto.
 *
 * @param page null mostra a lista de páginas.
 * @param device null enquanto os dados ainda estão sendo lidos.
 */
@Composable
fun SettingsScreen(
    page: SettingsPage?,
    onPage: (SettingsPage?) -> Unit,
    onClose: () -> Unit,
    look: HomeLook,
    onLook: (HomeLook) -> Unit,
    phone: PhoneState,
    controls: PhoneControls,
    device: DeviceInfo?,
    isDefault: Boolean,
    notificationsAllowed: Boolean,
    system: SystemActions,
    setAsHome: () -> Unit,
    wallpaper: () -> Unit
) {
    BackHandler(page != null) { onPage(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
        AnimatedContent(
            page,
            transitionSpec = {
                val side = if (targetState != null) 1 else -1
                (slideInHorizontally(Material4Tokens.motion()) { it * side / 4 } + fadeIn(Material4Tokens.effects())) togetherWith
                    (slideOutHorizontally(Material4Tokens.effects()) { -it * side / 4 } + fadeOut(Material4Tokens.effects()))
            },
            label = "settings_page"
        ) { shown ->
            Page(stringResource(shown?.title ?: R.string.settings_title), { if (shown == null) onClose() else onPage(null) }) {
                when (shown) {
                    null -> Root(phone, device, isDefault && phone.canWrite && phone.canSilence && notificationsAllowed, onPage, system)
                    SettingsPage.Look -> LookPage(look, onLook, wallpaper)
                    SettingsPage.Connections -> ConnectionsPage(phone, system)
                    SettingsPage.Display -> DisplayPage(phone, controls, system)
                    SettingsPage.Sound -> SoundPage(phone, controls, system)
                    SettingsPage.Notifications ->
                        if (notificationsAllowed) Text(stringResource(R.string.notifications_ok), Modifier.padding(horizontal = 8.dp)) else NotificationAccess(system)
                    SettingsPage.Battery -> M4Gauge(
                        phone.batteryLevel, percent(phone.batteryLevel),
                        stringResource(if (phone.charging) R.string.state_charging else R.string.state_battery),
                        Modifier.fillMaxWidth(), warning = phone.batteryLevel < 0.15f && !phone.charging
                    )
                    SettingsPage.Storage -> device?.let { StoragePage(it) }
                    SettingsPage.Apps -> M4SegmentedList(listOf(permissionRow(R.string.set_home, R.string.set_home_body, R.drawable.ic_pin, isDefault, setAsHome)))
                    SettingsPage.Permissions -> PermissionsPage(phone, isDefault, notificationsAllowed, system, setAsHome)
                    SettingsPage.About -> device?.let { AboutPage(it) }
                    SettingsPage.Security, SettingsPage.System -> {}
                }
                if (shown != null && shown != SettingsPage.Connections) Links(shown.links, system)
            }
        }
    }
}

@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    val collapsed by remember { derivedStateOf { scroll.value > 80 } }
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 720.dp)) {
            M4TopBar(title, onBack = onBack, collapsed = collapsed)
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) { content() }
        }
    }
}

@Composable
private fun Root(phone: PhoneState, device: DeviceInfo?, allAllowed: Boolean, onPage: (SettingsPage?) -> Unit, system: SystemActions) {
    var query by rememberSaveable { mutableStateOf("") }
    M4SearchField(query, { query = it }, stringResource(R.string.settings_search))
    if (query.isNotBlank()) {
        SearchResults(query, onPage, system)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        M4Gauge(
            phone.batteryLevel, percent(phone.batteryLevel), stringResource(R.string.page_battery),
            Modifier.weight(1f).clickable(null, indication = null) { onPage(SettingsPage.Battery) }, warning = phone.batteryLevel < 0.15f && !phone.charging
        )
        M4Gauge(
            device?.storageUsed ?: 0f, percent(device?.storageUsed ?: 0f), stringResource(R.string.gauge_storage),
            Modifier.weight(1f).clickable(null, indication = null) { onPage(SettingsPage.Storage) }, warning = (device?.storageUsed ?: 0f) > 0.92f
        )
        M4Gauge(
            device?.ramUsed ?: 0f, percent(device?.ramUsed ?: 0f), stringResource(R.string.gauge_ram),
            Modifier.weight(1f).clickable(null, indication = null) { onPage(SettingsPage.Storage) }
        )
    }
    if (!allAllowed) PageRows(listOf(SettingsPage.Permissions), onPage)
    PageRows(listOf(SettingsPage.Look), onPage)
    PageRows(listOf(SettingsPage.Connections, SettingsPage.Display, SettingsPage.Sound, SettingsPage.Notifications), onPage)
    PageRows(listOf(SettingsPage.Battery, SettingsPage.Storage, SettingsPage.Apps), onPage)
    PageRows(listOfNotNull(SettingsPage.Security, SettingsPage.System, SettingsPage.Permissions.takeIf { allAllowed }, SettingsPage.About), onPage)
}

@Composable
private fun PageRows(pages: List<SettingsPage>, onPage: (SettingsPage) -> Unit) = M4SegmentedList(
    pages.map { page -> M4ListRow(stringResource(page.title), stringResource(page.body), { Icon(painterResource(page.icon), null) }) { onPage(page) } }
)

@Composable
private fun SearchResults(query: String, onPage: (SettingsPage) -> Unit, system: SystemActions) {
    val wanted = query.trim().plain()
    val rows = SettingsPage.entries.flatMap { page ->
        val pageTitle = stringResource(page.title)
        val icon = @Composable { Icon(painterResource(page.icon), null) }
        val own = (listOf(page.title) + page.controls).map { title ->
            M4ListRow(stringResource(title), pageTitle.takeIf { title != page.title }, icon) { onPage(page) }
        }
        own + page.links.map { link -> M4ListRow(stringResource(link.title), pageTitle, icon, { External() }) { system.open(link.page) } }
    }.filter { wanted in it.title.plain() }.sortedByDescending { it.title.plain().startsWith(wanted) }
    if (rows.isEmpty()) Text(stringResource(R.string.settings_none), Modifier.padding(8.dp)) else M4SegmentedList(rows)
}

/** Marca as linhas que saem do app para uma página do Android. */
@Composable
private fun External() = Icon(painterResource(R.drawable.ic_open), stringResource(R.string.opens_android), Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Links(links: List<SystemLink>, system: SystemActions) {
    if (links.isEmpty()) return
    Group(R.string.links_title) {
        M4SegmentedList(links.map { link -> M4ListRow(stringResource(link.title), trailing = { External() }) { system.open(link.page) } })
    }
}

@Composable
private fun Group(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(title), Modifier.padding(start = 8.dp, top = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}

@Composable
private fun switchRow(@StringRes title: Int, @StringRes body: Int?, on: Boolean, onChange: (Boolean) -> Unit) =
    M4ListRow(stringResource(title), body?.let { stringResource(it) }, trailing = { M4Switch(on, null) }) { onChange(!on) }

@Composable
private fun LookPage(look: HomeLook, onLook: (HomeLook) -> Unit, wallpaper: () -> Unit) {
    val shape = m4Shape(56.dp * look.iconScale * look.form.corner)
    Surface(shape = m4Shape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        // Amostra que muda junto com as escolhas.
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(look.columns) { index ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val color = lerp(look.accent.color, MaterialTheme.colorScheme.secondary, index / (look.columns - 1f))
                    Box(Modifier.size(44.dp * look.iconScale).background(color, shape))
                    if (look.showLabels) Box(Modifier.size(28.dp, 6.dp).background(MaterialTheme.colorScheme.outline, M4Pill))
                }
            }
        }
    }
    Group(R.string.look_accent) {
        M4ColorChoice(Accent.entries.map { stringResource(it.label) to it.color }, look.accent.ordinal, { onLook(look.copy(accent = Accent.entries[it])) })
    }
    Group(R.string.look_form) {
        M4ButtonGroup(IconForm.entries.map { stringResource(it.label) }, look.form.ordinal, { onLook(look.copy(form = IconForm.entries[it])) })
    }
    Group(R.string.look_columns) {
        M4ButtonGroup(HomeLook.Columns.map { "$it" }, look.columns - HomeLook.Columns.first, { onLook(look.copy(columns = HomeLook.Columns.first + it)) })
    }
    val scale = HomeLook.IconScale
    M4Slider(
        stringResource(R.string.look_icon_size), (look.iconScale - scale.start) / (scale.endInclusive - scale.start),
        { onLook(look.copy(iconScale = scale.start + it * (scale.endInclusive - scale.start))) }
    )
    M4Slider(stringResource(R.string.look_dim), look.dim / HomeLook.MaxDim, { onLook(look.copy(dim = it * HomeLook.MaxDim)) })
    M4SegmentedList(
        listOf(
            switchRow(R.string.look_labels, null, look.showLabels) { onLook(look.copy(showLabels = it)) },
            switchRow(R.string.look_dots, R.string.look_dots_body, look.showDots) { onLook(look.copy(showDots = it)) },
            switchRow(R.string.look_clock, null, look.showClock) { onLook(look.copy(showClock = it)) },
            M4ListRow(stringResource(R.string.home_wallpaper), trailing = { External() }, onClick = wallpaper)
        )
    )
}

@Composable
private fun ConnectionsPage(phone: PhoneState, system: SystemActions) {
    Text(stringResource(R.string.connections_note), Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    M4SegmentedList(
        SettingsPage.Connections.links.mapNotNull { link ->
            val on = when (link.page) {
                SystemPage.WifiList -> phone.wifi
                SystemPage.Bluetooth -> phone.bluetooth ?: return@mapNotNull null
                SystemPage.Airplane -> phone.airplane
                else -> null
            }
            val body = on?.let { stringResource(if (it) R.string.set_on else R.string.set_off) }
            M4ListRow(stringResource(link.title), body, trailing = { External() }) { system.open(link.page) }
        }
    )
}

/** Pedido de uma permissão que falta para os controles abaixo dele. */
@Composable
private fun Ask(@StringRes text: Int, onAllow: () -> Unit) {
    Surface(shape = m4Shape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(text))
            M4Button(stringResource(R.string.allow), onAllow, Modifier.fillMaxWidth())
        }
    }
}

private val Timeouts = listOf(15, 30, 60, 120, 300, 600)

@Composable
private fun DisplayPage(phone: PhoneState, controls: PhoneControls, system: SystemActions) {
    if (!phone.canWrite) {
        Ask(R.string.display_ask, system.allowWrite)
        return
    }
    M4Slider(stringResource(R.string.set_brightness), phone.brightness, { controls.setBrightness(it) })
    M4SegmentedList(
        listOf(
            switchRow(R.string.set_auto_brightness, R.string.set_auto_brightness_body, phone.autoBrightness) { controls.setAutoBrightness(it) },
            switchRow(R.string.set_rotate, null, phone.autoRotate) { controls.setAutoRotate(it) }
        )
    )
    Group(R.string.set_timeout) {
        val names = Timeouts.map { if (it < 60) stringResource(R.string.seconds, it) else stringResource(R.string.minutes, it / 60) }
        M4ChoiceChips(names, Timeouts.indexOf(phone.screenTimeoutMs / 1000), { controls.setScreenTimeout(Timeouts[it] * 1000) })
    }
}

@Composable
private fun SoundPage(phone: PhoneState, controls: PhoneControls, system: SystemActions) {
    listOf(
        PhoneVolume.Media to R.string.set_volume_media, PhoneVolume.Ring to R.string.set_volume_ring,
        PhoneVolume.Notification to R.string.set_volume_notification, PhoneVolume.Alarm to R.string.set_volume_alarm
    ).forEach { (volume, title) -> M4Slider(stringResource(title), phone.volumes[volume] ?: 0f, { controls.setVolume(volume, it) }) }
    Group(R.string.set_ringer) {
        M4ButtonGroup(RingerMode.entries.map { stringResource(ringerLabel(it)) }, phone.ringer.ordinal, {
            val mode = RingerMode.entries[it]
            if (mode == RingerMode.Silent && !phone.canSilence) system.allowSilence() else controls.setRinger(mode)
        })
    }
    val touchSounds = switchRow(R.string.set_touch_sounds, null, phone.touchSounds) {
        if (phone.canWrite) controls.setTouchSounds(it) else system.allowWrite()
    }
    M4SegmentedList(listOf(switchRow(R.string.set_dnd, R.string.set_dnd_body, phone.doNotDisturb) { toggleDoNotDisturb(controls, system) }, touchSounds))
}

@Composable
private fun StoragePage(device: DeviceInfo) {
    val context = LocalContext.current
    val size = { bytes: Long -> Formatter.formatShortFileSize(context, bytes) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        M4Gauge(
            device.storageUsed, percent(device.storageUsed), stringResource(R.string.storage_free, size(device.storageFree), size(device.storageTotal)),
            Modifier.weight(1f), warning = device.storageUsed > 0.92f
        )
        M4Gauge(device.ramUsed, percent(device.ramUsed), stringResource(R.string.ram_free, size(device.ramFree), size(device.ramTotal)), Modifier.weight(1f))
    }
}

@Composable
private fun permissionRow(@StringRes title: Int, @StringRes body: Int, icon: Int, allowed: Boolean, onAllow: () -> Unit) = M4ListRow(
    stringResource(title), stringResource(body), { Icon(painterResource(icon), null) },
    trailing = {
        Text(
            stringResource(if (allowed) R.string.allowed else R.string.allow), style = MaterialTheme.typography.labelLarge,
            color = with(MaterialTheme.colorScheme) { if (allowed) onSurfaceVariant else primary }
        )
    },
    onClick = onAllow
)

@Composable
private fun PermissionsPage(phone: PhoneState, isDefault: Boolean, notificationsAllowed: Boolean, system: SystemActions, setAsHome: () -> Unit) {
    M4SegmentedList(
        listOf(
            permissionRow(R.string.set_home, R.string.permission_home_body, R.drawable.ic_pin, isDefault, setAsHome),
            permissionRow(R.string.permission_write, R.string.permission_write_body, R.drawable.ic_sun, phone.canWrite, system.allowWrite),
            permissionRow(R.string.permission_silence, R.string.permission_silence_body, R.drawable.ic_moon, phone.canSilence, system.allowSilence)
        )
    )
    if (notificationsAllowed) {
        M4SegmentedList(listOf(permissionRow(R.string.permission_notifications, R.string.permission_notifications_body, R.drawable.ic_bell, true, system.allowNotifications)))
    } else {
        Group(R.string.permission_notifications) { NotificationAccess(system) }
    }
}

@Composable
private fun AboutPage(device: DeviceInfo) {
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    val lines = listOfNotNull(
        R.string.about_name to device.name,
        R.string.about_model to device.model,
        R.string.about_android to "${device.android} (SDK ${device.sdk})",
        device.securityPatch?.let { R.string.about_patch to it },
        R.string.about_ram to Formatter.formatShortFileSize(context, device.ramTotal),
        R.string.about_app to version
    )
    Surface(shape = m4Shape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            lines.forEach { (title, value) ->
                Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(title), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, Modifier.weight(1.4f), textAlign = TextAlign.End)
                }
            }
        }
    }
}

private fun percent(value: Float) = "${(value * 100).roundToInt()}%"
