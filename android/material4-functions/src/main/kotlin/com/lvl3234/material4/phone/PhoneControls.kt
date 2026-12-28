package com.lvl3234.material4.phone

import android.app.Notification
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Volumes que um app pode mudar. */
enum class PhoneVolume(internal val stream: Int) {
    Media(AudioManager.STREAM_MUSIC),
    Ring(AudioManager.STREAM_RING),
    Notification(AudioManager.STREAM_NOTIFICATION),
    Alarm(AudioManager.STREAM_ALARM)
}

enum class RingerMode(internal val value: Int) {
    Sound(AudioManager.RINGER_MODE_NORMAL),
    Vibrate(AudioManager.RINGER_MODE_VIBRATE),
    Silent(AudioManager.RINGER_MODE_SILENT)
}

/** Retrato do aparelho. Os valores de brilho e volume vão de 0 a 1. */
data class PhoneState(
    /** Permissão para mudar brilho, giro da tela e tempo até apagar. */
    val canWrite: Boolean = false,
    /** Permissão para mudar o Não perturbe e silenciar o toque. */
    val canSilence: Boolean = false,
    val brightness: Float = 0f,
    val autoBrightness: Boolean = false,
    val autoRotate: Boolean = false,
    val screenTimeoutMs: Int = 0,
    val touchSounds: Boolean = false,
    val volumes: Map<PhoneVolume, Float> = emptyMap(),
    val ringer: RingerMode = RingerMode.Sound,
    val doNotDisturb: Boolean = false,
    val torch: Boolean = false,
    val hasTorch: Boolean = false,
    val wifi: Boolean = false,
    /** null quando o aparelho não tem Bluetooth. */
    val bluetooth: Boolean? = null,
    val airplane: Boolean = false,
    val batteryLevel: Float = 0f,
    val charging: Boolean = false
)

/**
 * Lê e muda o que o Android deixa um app comum mudar. Wi-Fi, Bluetooth, dados móveis e modo avião só podem ser lidos:
 * para mudá-los, abra a página do sistema com [SystemPage].
 *
 * O app precisa declarar `WRITE_SETTINGS`, `ACCESS_NOTIFICATION_POLICY`, `ACCESS_WIFI_STATE` e, até o Android 11, `BLUETOOTH`.
 * Sem a permissão da pessoa, as mudanças devolvem false e nada acontece.
 */
class PhoneControls(context: Context) {
    private val context = context.applicationContext
    private val resolver = this.context.contentResolver
    private val audio = this.context.getSystemService(AudioManager::class.java)
    private val notifications = this.context.getSystemService(NotificationManager::class.java)
    private val cameras = this.context.getSystemService(CameraManager::class.java)
    private val torchCamera: String? by lazy {
        runCatching {
            cameras?.cameraIdList?.firstOrNull { cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull()
    }
    private var torch = false
    private val _state = MutableStateFlow(PhoneState())
    val state: StateFlow<PhoneState> = _state.asStateFlow()

    private val main = Handler(Looper.getMainLooper())
    // O volume e o brilho também ficam nos ajustes do sistema, então este observador vê os dois mudarem.
    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = refreshSoon()
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshSoon()
    }
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCamera) { torch = enabled; refresh() }
        }
    }
    private var started = false
    private val refreshNow = Runnable { refresh() }

    /** Passa a acompanhar mudanças feitas em qualquer lugar. Chame [stop] quando a tela sair de vista. */
    fun start() {
        refresh()
        if (started) return
        started = true
        resolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        val filter = IntentFilter().apply {
            listOf(
                WifiManager.WIFI_STATE_CHANGED_ACTION, BluetoothAdapter.ACTION_STATE_CHANGED, Intent.ACTION_AIRPLANE_MODE_CHANGED,
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED, AudioManager.RINGER_MODE_CHANGED_ACTION, Intent.ACTION_BATTERY_CHANGED
            ).forEach(::addAction)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        runCatching { cameras?.registerTorchCallback(torchCallback, main) }
    }

    fun stop() {
        if (!started) return
        started = false
        main.removeCallbacks(refreshNow)
        resolver.unregisterContentObserver(observer)
        context.unregisterReceiver(receiver)
        runCatching { cameras?.unregisterTorchCallback(torchCallback) }
    }

    /** Arrastar um controle avisa muitas vezes seguidas. Basta ler tudo uma vez no fim. */
    private fun refreshSoon() {
        main.removeCallbacks(refreshNow)
        main.postDelayed(refreshNow, 120)
    }

    fun refresh() {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        _state.value = PhoneState(
            canWrite = Settings.System.canWrite(context),
            canSilence = notifications.isNotificationPolicyAccessGranted,
            brightness = brightnessToLevel(read(Settings.System.SCREEN_BRIGHTNESS, 128)),
            autoBrightness = read(Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
            autoRotate = read(Settings.System.ACCELEROMETER_ROTATION, 0) == 1,
            screenTimeoutMs = read(Settings.System.SCREEN_OFF_TIMEOUT, 30_000),
            touchSounds = read(Settings.System.SOUND_EFFECTS_ENABLED, 1) == 1,
            volumes = PhoneVolume.entries.associateWith {
                audio.getStreamVolume(it.stream) / audio.getStreamMaxVolume(it.stream).coerceAtLeast(1).toFloat()
            },
            ringer = RingerMode.entries.find { it.value == audio.ringerMode } ?: RingerMode.Sound,
            doNotDisturb = notifications.currentInterruptionFilter.let {
                it != NotificationManager.INTERRUPTION_FILTER_ALL && it != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            },
            torch = torch,
            hasTorch = torchCamera != null,
            wifi = runCatching { context.getSystemService(WifiManager::class.java).isWifiEnabled }.getOrDefault(false),
            bluetooth = runCatching { context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled }.getOrNull(),
            airplane = Settings.Global.getInt(resolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1,
            batteryLevel = battery?.let {
                it.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) / it.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1).toFloat()
            } ?: 0f,
            charging = (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        )
    }

    /** Desliga o brilho automático, porque com ele o Android ignora o valor escolhido. */
    fun setBrightness(level: Float) = Settings.System.canWrite(context) && slide({ it.copy(brightness = level, autoBrightness = false) }) {
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, levelToBrightness(level))
    }

    fun setAutoBrightness(on: Boolean) = write { Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, if (on) 1 else 0) }

    fun setAutoRotate(on: Boolean) = write { Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0) }

    fun setScreenTimeout(millis: Int) = write { Settings.System.putInt(resolver, Settings.System.SCREEN_OFF_TIMEOUT, millis) }

    fun setTouchSounds(on: Boolean) = write { Settings.System.putInt(resolver, Settings.System.SOUND_EFFECTS_ENABLED, if (on) 1 else 0) }

    fun setVolume(volume: PhoneVolume, level: Float): Boolean {
        val rings = volume == PhoneVolume.Ring || volume == PhoneVolume.Notification
        // Zerar o toque liga o silencioso, e isso exige permissão.
        val lowest = if (rings && !notifications.isNotificationPolicyAccessGranted) 1 else 0
        val max = audio.getStreamMaxVolume(volume.stream).coerceAtLeast(1)
        val index = (level * max).roundToInt().coerceAtLeast(lowest)
        return slide({ it.copy(volumes = it.volumes + (volume to index / max.toFloat())) }) { audio.setStreamVolume(volume.stream, index, 0) }
    }

    fun setRinger(mode: RingerMode) = change { audio.ringerMode = mode.value }

    /**
     * Liga ou desliga o Não perturbe. Do Android 15 em diante, só dá para desligar o que este app ligou:
     * se continuar ligado, devolve false.
     */
    fun setDoNotDisturb(on: Boolean) = notifications.isNotificationPolicyAccessGranted && change {
        notifications.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL)
    } && state.value.doNotDisturb == on

    fun setTorch(on: Boolean): Boolean = torchCamera?.let { camera -> change { cameras.setTorchMode(camera, on); torch = on } } ?: false

    private fun read(name: String, default: Int) = Settings.System.getInt(resolver, name, default)

    private fun write(action: () -> Unit) = Settings.System.canWrite(context) && change(action)

    /** Mostra já o valor novo e confere o do aparelho depois, para o controle acompanhar o dedo. */
    private fun slide(shown: (PhoneState) -> PhoneState, action: () -> Unit): Boolean {
        val worked = runCatching(action).isSuccess
        if (worked) _state.value = shown(_state.value)
        refreshSoon()
        return worked
    }

    /** Fabricantes podem recusar uma mudança mesmo com a permissão dada. */
    private fun change(action: () -> Unit): Boolean = runCatching(action).isSuccess.also { refresh() }
}

/** O olho percebe melhor as mudanças no escuro, então a primeira metade do controle mexe pouco no valor real. */
internal fun levelToBrightness(level: Float): Int = (level.coerceIn(0f, 1f).toDouble().pow(2.2) * 254).roundToInt() + 1

internal fun brightnessToLevel(value: Int): Float = ((value - 1) / 254.0).coerceIn(0.0, 1.0).pow(1 / 2.2).toFloat()
