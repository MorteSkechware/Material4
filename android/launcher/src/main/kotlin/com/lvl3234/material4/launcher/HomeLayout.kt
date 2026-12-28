package com.lvl3234.material4.launcher

import org.json.JSONArray
import org.json.JSONObject

/** O que ocupa um lugar na tela inicial. [key] não muda enquanto o item existir. */
sealed interface HomeItem {
    val key: String
    val packages: List<String>
}

data class HomeApp(val packageName: String) : HomeItem {
    override val key get() = packageName
    override val packages get() = listOf(packageName)
}

data class HomeFolder(val id: String, val name: String, override val packages: List<String>) : HomeItem {
    override val key get() = "$PREFIX$id"

    private companion object {
        /** Nome de pacote não aceita dois-pontos, então a chave nunca se confunde com a de um app. */
        const val PREFIX = "folder:"
    }
}

enum class HomeArea(val capacity: Int) { Dock(4), Grid(16) }

/**
 * Organização da tela inicial: o painel de baixo, a grade acima dele e a pilha de widgets.
 * As mudanças devolvem uma cópia; as que podem não caber devolvem null.
 */
data class HomeLayout(
    val dock: List<HomeItem> = emptyList(),
    val grid: List<HomeItem> = emptyList(),
    val widgets: List<HomeWidget> = emptyList()
) {
    val items get() = dock + grid
    val packages get() = items.flatMap { it.packages }

    operator fun get(area: HomeArea) = if (area == HomeArea.Dock) dock else grid

    fun find(key: String): HomeItem? = items.find { it.key == key }

    fun areaOf(key: String): HomeArea? = HomeArea.entries.find { area -> this[area].any { it.key == key } }

    private fun with(area: HomeArea, items: List<HomeItem>) = if (area == HomeArea.Dock) copy(dock = items) else copy(grid = items)

    /** Troca cada item pelo resultado de [change]; null tira o item. */
    private fun mapItems(change: (HomeItem) -> HomeItem?) = copy(dock = dock.mapNotNull(change), grid = grid.mapNotNull(change))

    /** Só com os pacotes aceitos por [keep]. Uma pasta com um app só vira esse app. */
    fun filterPackages(keep: (String) -> Boolean) = mapItems { item ->
        val kept = item.packages.filter(keep)
        when {
            kept.isEmpty() -> null
            item is HomeFolder && kept.size > 1 -> item.copy(packages = kept)
            else -> HomeApp(kept.first())
        }
    }

    fun remove(packageName: String) = filterPackages { it != packageName }

    /** Põe o app no fim da grade, ou no painel se ela estiver cheia. */
    fun add(packageName: String): HomeLayout? {
        val area = listOf(HomeArea.Grid, HomeArea.Dock).find { this[it].size < it.capacity } ?: return null
        return with(area, this[area] + HomeApp(packageName))
    }

    /** Leva o item para [index] de [area]. Se ela estiver cheia, ele troca de lugar com quem está ali. */
    fun move(key: String, area: HomeArea, index: Int): HomeLayout {
        val from = areaOf(key) ?: return this
        val item = find(key) ?: return this
        val source = this[from].toMutableList()
        val start = source.indexOf(item)
        source.removeAt(start)
        if (from == area) return with(area, source.apply { add(index.coerceIn(0, size), item) })
        val target = this[area].toMutableList()
        if (target.size < area.capacity) {
            target.add(index.coerceIn(0, target.size), item)
        } else {
            val place = index.coerceIn(target.indices)
            source.add(start, target[place])
            target[place] = item
        }
        return with(from, source).with(area, target)
    }

    /** Junta um app a outro, em uma pasta nova, ou a uma pasta que já existe. Pastas não entram em pastas. */
    fun merge(key: String, onto: String, newFolder: (List<String>) -> HomeFolder): HomeLayout {
        val app = find(key) as? HomeApp ?: return this
        val target = find(onto) ?: return this
        if (key == onto) return this
        val packages = target.packages + app.packageName
        val folder = if (target is HomeFolder) target.copy(packages = packages) else newFolder(packages)
        return mapItems { item -> if (item == target) folder else item.takeIf { it != app } }
    }

    fun rename(id: String, name: String) = mapItems { if (it is HomeFolder && it.id == id) it.copy(name = name) else it }

    /** Tira um app da pasta e o deixa no fim da grade. */
    fun takeOut(packageName: String): HomeLayout? = remove(packageName).add(packageName)

    /** Desfaz a pasta: o primeiro app fica no lugar dela, e os outros vão para o fim da grade. */
    fun dissolve(id: String): HomeLayout? {
        val folder = items.find { it is HomeFolder && it.id == id } ?: return null
        val first = mapItems { if (it == folder) HomeApp(folder.packages.first()) else it }
        return folder.packages.drop(1).fold(first as HomeLayout?) { layout, name -> layout?.add(name) }
    }

    fun resizeWidget(id: Int, size: WidgetSize) = copy(widgets = widgets.map { if (it.id == id) it.copy(size = size) else it })

    fun filterWidgets(keep: (Int) -> Boolean) = copy(widgets = widgets.filter { keep(it.id) })

    fun toJson(): String = JSONObject()
        .put("dock", dock.toJson())
        .put("grid", grid.toJson())
        .put("widgets", JSONArray(widgets.map { JSONObject().put("id", it.id).put("size", it.size.name) }))
        .toString()

    companion object {
        /** Do formato antigo, uma lista só: os quatro primeiros ficavam no painel. */
        fun of(packages: List<String>) = packages.map(::HomeApp).let { HomeLayout(it.take(HomeArea.Dock.capacity), it.drop(HomeArea.Dock.capacity)) }

        fun fromJson(json: String): HomeLayout = JSONObject(json).let {
            // A 3.1.0 ainda não tinha widgets.
            HomeLayout(it.getJSONArray("dock").toItems(), it.getJSONArray("grid").toItems(), it.optJSONArray("widgets")?.toWidgets().orEmpty())
        }

        private fun JSONArray.toWidgets() = (0 until length()).map(::getJSONObject).map { item ->
            HomeWidget(item.getInt("id"), WidgetSize.entries.find { it.name == item.optString("size") } ?: WidgetSize.Medium)
        }

        private fun List<HomeItem>.toJson() = JSONArray(map { item ->
            when (item) {
                is HomeApp -> item.packageName
                is HomeFolder -> JSONObject().put("id", item.id).put("name", item.name).put("apps", JSONArray(item.packages))
            }
        })

        private fun JSONArray.toItems(): List<HomeItem> = (0 until length()).map { index ->
            when (val item = get(index)) {
                is JSONObject -> {
                    val apps = item.getJSONArray("apps")
                    HomeFolder(item.getString("id"), item.getString("name"), (0 until apps.length()).map(apps::getString))
                }
                else -> HomeApp(item as String)
            }
        }
    }
}
