package com.lvl3234.material4.state

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DeviceTierConfig(
    val isLowSpec: Boolean,
    val enableBlur: Boolean,
    val enableDynamicShadows: Boolean,
    val maxVisibleDockItems: Int
)

/** Estado do modo dev, compartilhado entre o app e o tile das Configurações rápidas. */
object DevModeController {
    private const val PREFS = "material4_dev_mode"
    private const val KEY_ENABLED = "enabled"

    private var prefs: SharedPreferences? = null

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _inspectorSheetOpen = MutableStateFlow(false)
    val inspectorSheetOpen: StateFlow<Boolean> = _inspectorSheetOpen.asStateFlow()

    private val _tierConfig = MutableStateFlow(tierFor(lowSpec = false))
    val tierConfig: StateFlow<DeviceTierConfig> = _tierConfig.asStateFlow()

    private val _rotaryDockOpen = MutableStateFlow(false)
    val rotaryDockOpen: StateFlow<Boolean> = _rotaryDockOpen.asStateFlow()

    /**
     * Restaura o estado salvo e detecta o perfil do aparelho. O sistema pode iniciar o processo só para mostrar o tile,
     * por isso tanto o tile quanto a Activity chamam esta função. Repetir a chamada não tem efeito.
     */
    fun init(context: Context) {
        if (prefs != null) return
        val stored = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = stored
        _isEnabled.value = stored.getBoolean(KEY_ENABLED, false)

        val memory = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        detectDeviceTier((memory.totalMem / (1024 * 1024)).toInt(), Build.VERSION.SDK_INT)
    }

    fun setEnabled(enabled: Boolean) {
        _isEnabled.value = enabled
        prefs?.edit()?.putBoolean(KEY_ENABLED, enabled)?.apply()
        if (!enabled) {
            _inspectorSheetOpen.value = false
        }
    }

    fun toggleEnabled() = setEnabled(!_isEnabled.value)

    fun setInspectorSheetOpen(open: Boolean) {
        if (_isEnabled.value) {
            _inspectorSheetOpen.value = open
        }
    }

    fun setRotaryDockOpen(open: Boolean) {
        _rotaryDockOpen.value = open
    }

    /** Calcula o perfil do aparelho e o publica em [tierConfig]. */
    fun detectDeviceTier(ramMb: Int, sdkInt: Int): DeviceTierConfig {
        val config = tierFor(lowSpec = ramMb <= 4096 || sdkInt < 31)
        _tierConfig.value = config
        return config
    }

    private fun tierFor(lowSpec: Boolean) = DeviceTierConfig(
        isLowSpec = lowSpec,
        enableBlur = !lowSpec,
        enableDynamicShadows = !lowSpec,
        maxVisibleDockItems = if (lowSpec) 6 else 10
    )
}
