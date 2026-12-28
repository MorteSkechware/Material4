package com.lvl3234.material4.launcher

import android.content.Context
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeLayoutTest {
    private fun layout(count: Int) = HomeLayout.of((0 until count).map { "a$it" })
    private fun folder(packages: List<String>) = HomeFolder("1", "Jogos", packages)
    private fun List<HomeItem>.names() = map { (it as? HomeApp)?.packageName ?: (it as HomeFolder).name }

    @Test
    fun `mover na mesma area muda a ordem`() {
        val layout = layout(4)
        assertEquals(listOf("a1", "a2", "a0", "a3"), layout.move("a0", HomeArea.Dock, 2).dock.names())
        assertEquals(listOf("a3", "a0", "a1", "a2"), layout.move("a3", HomeArea.Dock, -1).dock.names())
        assertEquals(layout, layout.move("nada", HomeArea.Dock, 0))
    }

    @Test
    fun `mover para uma area cheia troca os dois de lugar`() {
        val moved = layout(6).move("a5", HomeArea.Dock, 1)
        assertEquals(listOf("a0", "a5", "a2", "a3"), moved.dock.names())
        assertEquals(listOf("a4", "a1"), moved.grid.names())
        assertEquals(listOf("a4", "a5", "a0"), layout(6).move("a0", HomeArea.Grid, 9).grid.names())
    }

    @Test
    fun `juntar cria ou aumenta a pasta, mas nunca poe pasta dentro de pasta`() {
        val one = layout(6).merge("a5", "a1", ::folder)
        assertEquals(listOf("a0", "Jogos", "a2", "a3"), one.dock.names())
        val two = one.merge("a4", "folder:1", ::folder)
        assertEquals(listOf("a1", "a5", "a4"), two.dock[1].packages)
        assertEquals(emptyList<HomeItem>(), two.grid)
        assertEquals(two, two.merge("folder:1", "a0", ::folder))
        assertEquals(two, two.merge("a0", "a0", ::folder))
    }

    @Test
    fun `tirar apps desfaz a pasta que fica com um so`() {
        val layout = layout(3).merge("a2", "a1", ::folder)
        assertEquals(listOf("a0", "a1"), layout.remove("a2").dock.names())
        assertEquals(listOf("a2"), layout.takeOut("a2")!!.grid.names())
        assertEquals(listOf("a0"), layout.filterPackages { it == "a0" }.dock.names())
        val undone = layout.dissolve("1")!!
        assertEquals(listOf("a0", "a1"), undone.dock.names())
        assertEquals(listOf("a2"), undone.grid.names())
    }

    @Test
    fun `tela cheia nao perde nada`() {
        val full = layout(HomeArea.Dock.capacity + HomeArea.Grid.capacity)
        assertNull(full.add("novo"))
        val folder = full.merge("a19", "a0", ::folder)
        val again = folder.add("novo")!!
        assertNull("não cabe o que sairia da pasta", again.dissolve("1"))
        assertEquals(21, again.packages.size)
    }

    @Test
    fun `organizacao fica salva e a lista antiga e aproveitada`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("material4_home", Context.MODE_PRIVATE)
        assertEquals(listOf("a0"), HomeStore(context) { listOf("a0") }.layout.value.packages)

        prefs.edit().putString("pinned", "b0,b1,b2,b3,b4").commit()
        val store = HomeStore(context) { listOf("a0") }
        assertEquals(listOf("b0", "b1", "b2", "b3"), store.layout.value.dock.names())
        assertEquals(listOf("b4"), store.layout.value.grid.names())

        val changed = store.layout.value.merge("b4", "b1", ::folder).rename("1", "Jogos, \"favoritos\"")
            .copy(widgets = listOf(HomeWidget(3, WidgetSize.Large)))
        store.save(changed)
        assertEquals(changed, HomeStore(context).layout.value)
    }

    @Test
    fun `lugar sob o dedo e o mesmo onde o item e desenhado`() {
        val slots = HomeSlots(width = 400f, height = 800f, rowHeight = 100f, panelHeight = 90f, gap = 10f, dockCount = 3, gridCount = 6)
        for (slot in (0..2).map { HomeSlot(HomeArea.Dock, it) } + (0..5).map { HomeSlot(HomeArea.Grid, it) }) {
            val found = slots.at(slots.bounds(slot).center)
            assertEquals(slot.area to slot.index, found.area to found.index)
        }
        assertEquals("espaço vazio é o fim", 6, slots.at(androidx.compose.ui.geometry.Offset(390f, 650f)).index)
        assertEquals(6, slots.at(androidx.compose.ui.geometry.Offset(10f, 20f)).index)
    }

    @Test
    fun `mudar os apps nao mexe nos widgets, e a 3_1_0 e lida sem eles`() {
        val layout = layout(6).copy(widgets = listOf(HomeWidget(1, WidgetSize.Small), HomeWidget(2, WidgetSize.Small)))
        val changed = layout.move("a5", HomeArea.Dock, 0).merge("a4", "a1", ::folder).remove("a2").resizeWidget(2, WidgetSize.Large)
        assertEquals(listOf(WidgetSize.Small, WidgetSize.Large), changed.widgets.map { it.size })
        assertEquals(listOf(2), changed.filterWidgets { it == 2 }.widgets.map { it.id })
        assertEquals(emptyList<HomeWidget>(), HomeLayout.fromJson("""{"dock":["a0"],"grid":[]}""").widgets)
    }

    @Test
    fun `widget novo comeca no menor tamanho em que cabe`() {
        assertEquals(WidgetSize.Small, WidgetSize.fitting(100.dp, 800.dp))
        assertEquals(WidgetSize.Medium, WidgetSize.fitting(150.dp, 800.dp))
        assertEquals(WidgetSize.Large, WidgetSize.fitting(900.dp, 800.dp))
    }
}
