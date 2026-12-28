package com.lvl3234.material4.launcher

import android.content.Context
import com.lvl3234.material4.ui.DockAppItem
import java.text.Normalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Apps fixados na tela inicial, na ordem em que foram fixados e guardados no aparelho. */
class PinnedApps(context: Context) {
    private val prefs = context.getSharedPreferences("material4_home", Context.MODE_PRIVATE)
    private val _packages = MutableStateFlow(prefs.getString(KEY, null)?.split(',')?.filter(String::isNotEmpty).orEmpty())
    val packages: StateFlow<List<String>> = _packages.asStateFlow()

    /** Fixa ou desafixa. Com a tela cheia, o fixado mais antigo dá lugar ao novo. */
    fun toggle(packageName: String) {
        val current = _packages.value
        val next = if (packageName in current) current - packageName else (current + packageName).takeLast(MAX)
        _packages.value = next
        prefs.edit().putString(KEY, next.joinToString(",")).apply()
    }

    companion object {
        const val MAX = 8
        private const val KEY = "pinned"
    }
}

/** Busca sem diferenciar acentos nem maiúsculas. Quem começa com o texto vem primeiro. */
fun List<DockAppItem>.search(query: String): List<DockAppItem> {
    val wanted = query.trim().plain()
    if (wanted.isEmpty()) return this
    return filter { wanted in it.label.plain() }.sortedByDescending { it.label.plain().startsWith(wanted) }
}

private val Accents = Regex("\\p{Mn}+")
private fun String.plain() = Normalizer.normalize(this, Normalizer.Form.NFD).replace(Accents, "").lowercase()
