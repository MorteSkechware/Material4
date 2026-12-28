package com.lvl3234.material4.launcher

import android.content.Context
import com.lvl3234.material4.ui.DockAppItem
import java.text.Normalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Organização da tela inicial, guardada no aparelho.
 *
 * @param initial apps usados só enquanto a pessoa não mudou nada.
 */
class HomeStore(context: Context, initial: () -> List<String> = { emptyList() }) {
    private val prefs = context.getSharedPreferences("material4_home", Context.MODE_PRIVATE)
    private val _layout = MutableStateFlow(load() ?: HomeLayout.of(initial()))
    val layout: StateFlow<HomeLayout> = _layout.asStateFlow()

    fun save(layout: HomeLayout) {
        _layout.value = layout
        prefs.edit().putString(KEY, layout.toJson()).apply()
    }

    private fun load(): HomeLayout? {
        prefs.getString(KEY, null)?.let { json -> return runCatching { HomeLayout.fromJson(json) }.getOrNull() }
        // Versões até a 3.0.0 guardavam só uma lista de pacotes.
        return prefs.getString(OLD_KEY, null)?.let { HomeLayout.of(it.split(',').filter(String::isNotEmpty)) }
    }

    private companion object {
        const val KEY = "layout"
        const val OLD_KEY = "pinned"
    }
}

/** Busca sem diferenciar acentos nem maiúsculas. Quem começa com o texto vem primeiro. */
fun List<DockAppItem>.search(query: String): List<DockAppItem> {
    val wanted = query.trim().plain()
    if (wanted.isEmpty()) return this
    return filter { wanted in it.label.plain() }.sortedByDescending { it.label.plain().startsWith(wanted) }
}

private val Accents = Regex("\\p{Mn}+")
internal fun String.plain() = Normalizer.normalize(this, Normalizer.Form.NFD).replace(Accents, "").lowercase()
