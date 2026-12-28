package com.lvl3234.material4.state

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DeviceTierConfig(
    val isLowSpec: Boolean,
    val enableBlur: Boolean,
    val enableDynamicShadows: Boolean,
    val maxVisibleDockItems: Int
)

/** Upgrade ou desinstalação em andamento. [progress] vai de 0 a 1, ou é null enquanto a porcentagem não for conhecida. */
data class UpgradeState(
    val isUpgrading: Boolean = false,
    val progress: Float? = 0f,
    val isUninstalling: Boolean = false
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

    private val _tokenOverlay = MutableStateFlow(false)
    val tokenOverlay: StateFlow<Boolean> = _tokenOverlay.asStateFlow()

    private val _upgrade = MutableStateFlow(UpgradeState())
    val upgrade: StateFlow<UpgradeState> = _upgrade.asStateFlow()

    private val _capsuleMessage = MutableStateFlow<String?>(null)
    val capsuleMessage: StateFlow<String?> = _capsuleMessage.asStateFlow()

    private val _dockPackages = MutableStateFlow(emptyList<String>())

    /** Apps escolhidos para o dock, na ordem em que aparecem. Vazio significa todos. */
    val dockPackages: StateFlow<List<String>> = _dockPackages.asStateFlow()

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
            _tokenOverlay.value = false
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

    fun setTokenOverlay(visible: Boolean) {
        if (_isEnabled.value) {
            _tokenOverlay.value = visible
        }
    }

    /** Começa um upgrade ainda sem porcentagem conhecida. */
    fun startUpgrade() {
        _upgrade.value = UpgradeState(isUpgrading = true, progress = null)
    }

    /** Começa uma desinstalação: os componentes ficam vermelhos e esvaziam conforme o progresso. */
    fun startUninstall() {
        _upgrade.value = UpgradeState(isUninstalling = true, progress = null)
    }

    /**
     * Vale para o que estiver em andamento. Sem uma desinstalação iniciada, conta como upgrade.
     * NaN, comum ao dividir por um tamanho ainda zerado, conta como porcentagem desconhecida.
     */
    fun setUpgradeProgress(progress: Float) = _upgrade.update {
        it.copy(isUpgrading = !it.isUninstalling, progress = progress.takeUnless(Float::isNaN)?.coerceIn(0f, 1f))
    }

    /** Encerra o que estiver em andamento. O upgrade mantém o último progresso; a desinstalação deixa tudo vazio. */
    fun finishUpgrade() = _upgrade.update { UpgradeState(progress = if (it.isUninstalling) 0f else it.progress ?: 0f) }

    /** Mostra uma mensagem curta em cápsula. null ou vazio esconde. */
    fun showCapsule(message: String?) {
        _capsuleMessage.value = message
    }

    fun setDockPackages(packages: List<String>) {
        _dockPackages.value = packages.distinct()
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
