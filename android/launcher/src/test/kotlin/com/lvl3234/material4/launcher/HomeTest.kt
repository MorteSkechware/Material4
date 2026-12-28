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
    private var pinned by mutableStateOf(listOf("app.Mapas"))
    private var layer by mutableStateOf(HomeLayer.Home)
    private var isDefault by mutableStateOf(true)

    private fun show() = compose.setContent {
        Material4Theme {
            HomeScreen(
                apps, pinned, emptyList(), isDefault, DeviceTierConfig.of(8192, 35), layer, { layer = it },
                HomeActions(
                    open = { done += "abrir ${it.label}" },
                    info = { done += "info ${it.label}" },
                    uninstall = { done += "desinstalar ${it.label}" },
                    togglePin = { pinned = pinned + it.packageName },
                    setAsHome = { done += "tela inicial" }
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
        assertTrue("app.Agenda" in pinned)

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

    @Test
    fun `fixados ficam salvos, em ordem e no maximo oito`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val store = PinnedApps(context)
        (1..9).forEach { store.toggle("app.$it") }
        store.toggle("app.5")
        assertEquals(listOf(2, 3, 4, 6, 7, 8, 9).map { "app.$it" }, PinnedApps(context).packages.value)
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
