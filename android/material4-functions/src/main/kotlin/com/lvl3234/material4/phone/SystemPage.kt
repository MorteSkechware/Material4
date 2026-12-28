package com.lvl3234.material4.phone

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/**
 * Páginas do Android que um app só pode abrir, não substituir.
 *
 * @param actions da mais específica para a mais geral. A primeira que o aparelho tiver é aberta.
 */
enum class SystemPage(private vararg val actions: String) {
    Settings(android.provider.Settings.ACTION_SETTINGS),
    Internet("android.settings.panel.action.INTERNET_CONNECTIVITY", android.provider.Settings.ACTION_WIRELESS_SETTINGS),
    Wifi("android.settings.panel.action.WIFI", android.provider.Settings.ACTION_WIFI_SETTINGS),
    WifiList(android.provider.Settings.ACTION_WIFI_SETTINGS),
    Bluetooth(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS),
    Airplane(android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS, android.provider.Settings.ACTION_WIRELESS_SETTINGS),
    MobileNetwork(android.provider.Settings.ACTION_NETWORK_OPERATOR_SETTINGS, android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS),
    DataUsage("android.settings.DATA_USAGE_SETTINGS", android.provider.Settings.ACTION_WIRELESS_SETTINGS),
    Nfc(android.provider.Settings.ACTION_NFC_SETTINGS),
    Vpn("android.settings.VPN_SETTINGS"),
    Cast("android.settings.CAST_SETTINGS"),
    Display(android.provider.Settings.ACTION_DISPLAY_SETTINGS),
    NightLight("android.settings.NIGHT_DISPLAY_SETTINGS", android.provider.Settings.ACTION_DISPLAY_SETTINGS),
    Sound(android.provider.Settings.ACTION_SOUND_SETTINGS),
    DoNotDisturb("android.settings.ZEN_MODE_SETTINGS", android.provider.Settings.ACTION_SOUND_SETTINGS),
    Notifications("android.settings.NOTIFICATION_SETTINGS", "android.settings.ALL_APPS_NOTIFICATION_SETTINGS", android.provider.Settings.ACTION_SETTINGS),
    Battery(Intent.ACTION_POWER_USAGE_SUMMARY, android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS),
    BatterySaver(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS),
    Storage(android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
    Apps(android.provider.Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS, android.provider.Settings.ACTION_APPLICATION_SETTINGS),
    DefaultApps(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
    Security(android.provider.Settings.ACTION_SECURITY_SETTINGS),
    Privacy(android.provider.Settings.ACTION_PRIVACY_SETTINGS),
    Location(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS),
    Accounts(android.provider.Settings.ACTION_SYNC_SETTINGS),
    Accessibility(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS),
    Language(android.provider.Settings.ACTION_LOCALE_SETTINGS),
    Keyboard(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS),
    DateTime(android.provider.Settings.ACTION_DATE_SETTINGS),
    Developer(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
    Update("android.settings.SYSTEM_UPDATE_SETTINGS", android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS),
    About(android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS);

    /** Devolve false se o aparelho não tiver nenhuma página dessas. */
    fun open(context: Context): Boolean = actions.any { action -> context.tryStart(Intent(action)) }
}

/** Página em que a pessoa libera a mudança de brilho, giro e tempo de tela. */
fun Context.requestWriteSettings(): Boolean =
    tryStart(Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", packageName, null)))

/** Página em que a pessoa libera o controle do Não perturbe. */
fun Context.requestSilenceAccess(): Boolean = tryStart(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))

/** Página em que a pessoa deixa o app ler as notificações. Leva direto a [service] do Android 11 em diante. */
fun Context.requestNotificationAccess(service: ComponentName): Boolean =
    (Build.VERSION.SDK_INT >= 30 && tryStart(
        Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, service.flattenToString())
    )) || tryStart(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

private fun Context.tryStart(intent: Intent): Boolean = runCatching { startActivity(intent) }.isSuccess
