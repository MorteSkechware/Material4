package com.lvl3234.material4.launcher

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.lvl3234.material4.ui.Material4Tokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/** Recorte dos ícones. [corner] é parte da largura do ícone. */
enum class IconForm(val corner: Float, @param:StringRes internal val label: Int) {
    Soft(0.29f, R.string.look_form_soft),
    Round(0.5f, R.string.look_form_round),
    Sharp(0.16f, R.string.look_form_sharp)
}

/** Cores de destaque. Todas claras, para o texto escuro por cima continuar legível. Vermelho fica só para apagar. */
enum class Accent(val color: Color, @param:StringRes internal val label: Int) {
    Mint(Material4Tokens.Primary, R.string.look_accent_mint),
    Cyan(Color(0xFF3FD8F5), R.string.look_accent_cyan),
    Blue(Color(0xFF7DB2FF), R.string.look_accent_blue),
    Purple(Color(0xFFB49CFF), R.string.look_accent_purple),
    Pink(Color(0xFFFF9BD2), R.string.look_accent_pink),
    Amber(Color(0xFFFFC857), R.string.look_accent_amber)
}

/** Aparência que a pessoa escolheu para a tela inicial. */
data class HomeLook(
    val accent: Accent = Accent.Mint,
    val columns: Int = 4,
    /** Multiplica o tamanho normal do ícone. */
    val iconScale: Float = 1f,
    val form: IconForm = IconForm.Soft,
    val showLabels: Boolean = true,
    val showDots: Boolean = true,
    val showClock: Boolean = true,
    /** Quanto o papel de parede escurece, de 0 a [MaxDim]. */
    val dim: Float = 0f
) {
    fun toJson(): String = JSONObject()
        .put("accent", accent.name).put("columns", columns).put("iconScale", iconScale.toDouble()).put("form", form.name)
        .put("labels", showLabels).put("dots", showDots).put("clock", showClock).put("dim", dim.toDouble())
        .toString()

    companion object {
        val Columns = 4..6
        val IconScale = 0.8f..1.2f
        const val MaxDim = 0.6f

        fun fromJson(json: String): HomeLook = JSONObject(json).run {
            val base = HomeLook()
            HomeLook(
                accent = Accent.entries.find { it.name == optString("accent") } ?: base.accent,
                columns = optInt("columns", base.columns).coerceIn(Columns),
                iconScale = optDouble("iconScale", 1.0).toFloat().coerceIn(IconScale),
                form = IconForm.entries.find { it.name == optString("form") } ?: base.form,
                showLabels = optBoolean("labels", true),
                showDots = optBoolean("dots", true),
                showClock = optBoolean("clock", true),
                dim = optDouble("dim", 0.0).toFloat().coerceIn(0f, MaxDim)
            )
        }
    }
}

/** Guarda a aparência. A tela inicial e os Ajustes têm cada um a sua instância, e as duas recebem as mudanças. */
class LookStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("material4_look", Context.MODE_PRIVATE)
    private val _look = MutableStateFlow(load())
    val look: StateFlow<HomeLook> = _look.asStateFlow()

    // O Android só guarda uma referência fraca do ouvinte, então ele precisa ficar neste campo.
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _look.value = load() }

    init { prefs.registerOnSharedPreferenceChangeListener(listener) }

    fun save(look: HomeLook) {
        _look.value = look
        prefs.edit().putString(KEY, look.toJson()).apply()
    }

    private fun load() = prefs.getString(KEY, null)?.let { runCatching { HomeLook.fromJson(it) }.getOrNull() } ?: HomeLook()

    private companion object { const val KEY = "look" }
}
