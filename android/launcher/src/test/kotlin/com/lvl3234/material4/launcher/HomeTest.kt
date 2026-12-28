package com.lvl3234.material4.launcher

import android.content.Intent
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.Material4Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class HomeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val apps = listOf("Agenda", "Câmera", "Mapas", "Música").map { DockAppItem("app.$it", it) }
    private val done = mutableListOf<String>()
    private var layout by mutableStateOf(HomeLayout.of(listOf("app.Mapas")))
    private var layer by mutableStateOf(HomeLayer.Home)
    private var isDefault by mutableStateOf(true)

    private fun show() = compose.setContent {
        Material4Theme {
            HomeScreen(
                apps, layout, { layout = it }, emptyList(), isDefault, DeviceTierConfig.of(8192, 35), layer, { layer = it },
                HomeActions(
                    open = { done += "abrir ${it.label}" },
                    info = { done += "info ${it.label}" },
                    uninstall = { done += "desinstalar ${it.label}" },
                    togglePin = { layout = layout.add(it.packageName)!! },
                    setAsHome = { done += "tela inicial" },
                    showFull = { done += "cheia" },
                    nameFolder = { "Pasta" }
                ),
                icon = { Box {} }
            )
        }
    }

    @Test
    fun `mostra so os fixados e abre ao tocar`() {
        show()
        compose.onNodeWithText("Agenda").assertDoesNotExist()
        compose.onNodeWithContentDescription("Mapas").performClick()
        assertEquals(listOf("abrir Mapas"), done)
    }

    @Test
    fun `arrastar para cima abre a lista, a busca ignora acentos e voltar fecha`() {
        show()
        compose.onRoot().performTouchInput { swipe(Offset(width / 2f, height * 0.6f), Offset(width / 2f, height * 0.2f)) }
        compose.waitForIdle()
        assertEquals(HomeLayer.Apps, layer)
        compose.onNodeWithContentDescription("Buscar apps").performTextInput("musi")
        compose.onNodeWithText("Música").assertIsDisplayed()
        compose.onNodeWithText("Agenda").assertDoesNotExist()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(HomeLayer.Home, layer)
        assertTrue(!compose.activity.isFinishing)
    }

    @Test
    fun `segurar um app permite fixar e desinstalar`() {
        layer = HomeLayer.Apps
        show()
        compose.onNodeWithText("Agenda").performTouchInput { longClick() }
        compose.onNodeWithText("Fixar").performClick()
        compose.waitForIdle()
        assertTrue("app.Agenda" in layout.packages)

        compose.onNodeWithText("Agenda").performTouchInput { longClick() }
        compose.onNodeWithText("Desafixar").assertIsDisplayed()
        compose.onNodeWithText("Desinstalar").performClick()
        assertEquals(listOf("desinstalar Agenda"), done)
    }

    @Test
    fun `convite para virar tela inicial so aparece quando ainda nao e`() {
        show()
        compose.onNodeWithText("Usar como tela inicial").assertDoesNotExist()
        isDefault = false
        compose.onNodeWithText("Usar como tela inicial").performClick()
        assertEquals(listOf("tela inicial"), done)
    }

    /** Segura o item em [from], arrasta até [to] em pequenos passos e solta. */
    private fun drag(from: String, to: Offset, wait: Long = 0) {
        val start = compose.onNodeWithContentDescription(from).fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput {
            down(start)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            for (step in 1..10) moveTo(start + (to - start) * (step / 10f))
        }
        compose.mainClock.advanceTimeBy(wait)
        compose.onRoot().performTouchInput { up() }
        compose.waitForIdle()
    }

    private fun center(label: String) = compose.onNodeWithContentDescription(label).fetchSemanticsNode().boundsInRoot.center

    @Test
    fun `arrastar um app sobre outro cria a pasta, que abre, muda de nome e se desfaz`() {
        layout = HomeLayout.of(listOf("app.Agenda", "app.Mapas", "app.Música"))
        show()
        drag("Agenda", center("Mapas"))
        val folder = layout.dock.first() as HomeFolder
        assertEquals(listOf("app.Mapas", "app.Agenda"), folder.packages)
        assertEquals(2, layout.dock.size)
        assertEquals("segurar e arrastar não abre o app", emptyList<String>(), done)

        compose.onNodeWithContentDescription("Pasta").performClick()
        compose.waitForIdle()
        assertEquals(HomeLayer.Folder, layer)
        compose.onNodeWithContentDescription("Nome da pasta").performTextReplacement("Dia a dia")
        assertEquals("Dia a dia", (layout.dock.first() as HomeFolder).name)

        compose.onNodeWithText("Agenda").performTouchInput { longClick() }
        compose.onNodeWithText("Tirar da pasta").performClick()
        compose.waitForIdle()
        assertEquals("sobrou um app, então a pasta fecha", HomeLayer.Home, layer)
        assertEquals(HomeLayout(listOf(HomeApp("app.Mapas"), HomeApp("app.Música")), listOf(HomeApp("app.Agenda"))), layout)
    }

    @Test
    fun `arrastar muda a ordem, com ou sem espera, e leva do painel para a tela`() {
        layout = HomeLayout.of(listOf("app.Agenda", "app.Mapas", "app.Música"))
        show()
        // Um pouco antes do fim da tela: fora do meio do último ícone.
        val edge = center("Música").let { Offset(it.x + 70f, it.y) }
        drag("Agenda", edge)
        assertEquals(listOf("app.Mapas", "app.Música", "app.Agenda"), layout.packages)
        drag("Mapas", center("Agenda").let { Offset(it.x + 70f, it.y) }, wait = 600)
        assertEquals(listOf("app.Música", "app.Agenda", "app.Mapas"), layout.packages)

        drag("Música", Offset(300f, 700f))
        assertEquals(listOf("app.Agenda", "app.Mapas"), layout.dock.flatMap { it.packages })
        assertEquals(listOf(HomeApp("app.Música")), layout.grid)
    }

    @Test
    fun `segurar sem mover so abre o menu`() {
        show()
        compose.onNodeWithContentDescription("Mapas").performTouchInput { longClick() }
        compose.onNodeWithText("Desafixar").assertIsDisplayed()
        assertEquals(HomeLayout.of(listOf("app.Mapas")), layout)
    }

    @Test
    fun `busca coloca primeiro quem comeca com o texto`() {
        val list = listOf("Google Maps", "Câmera", "Mapas").map { DockAppItem(it, it) }
        assertEquals(listOf("Mapas", "Google Maps"), list.search(" MAP ").map { it.label })
        assertEquals(list, list.search("  "))
    }

    @Test
    fun `sistema encontra a atividade como tela inicial`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(context.packageName)
        assertEquals(HomeActivity::class.java.name, context.packageManager.queryIntentActivities(home, 0).single().activityInfo.name)
    }
}
