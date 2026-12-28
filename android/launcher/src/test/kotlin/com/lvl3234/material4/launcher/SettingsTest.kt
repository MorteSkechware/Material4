package com.lvl3234.material4.launcher

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.lvl3234.material4.phone.PhoneControls
import com.lvl3234.material4.phone.PhoneState
import com.lvl3234.material4.phone.SystemPage
import com.lvl3234.material4.ui.Material4Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h740dp-xhdpi")
class SettingsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val done = mutableListOf<String>()
    private var page by mutableStateOf<SettingsPage?>(null)
    private var look by mutableStateOf(HomeLook())
    private var phone by mutableStateOf(PhoneState())

    private fun show() {
        val controls = PhoneControls(compose.activity)
        val system = SystemActions({ done += it.name }, { done += "escrever" }, { done += "silenciar" }, { done += "notificações" }, { done += "app" })
        compose.setContent {
            Material4Theme {
                SettingsScreen(
                    page, { page = it }, { done += "fechar" }, look, { look = it }, phone, controls, null,
                    isDefault = false, notificationsAllowed = false, system = system, setAsHome = { done += "início" }, wallpaper = {}
                )
            }
        }
    }

    @Test
    fun `busca sem acentos leva a pagina ou direto ao Android`() {
        show()
        compose.onNodeWithContentDescription("Buscar nos ajustes").performTextInput("localizacao")
        compose.onNodeWithText("Localização").performClick()
        assertEquals(listOf(SystemPage.Location.name), done)
    }

    @Test
    fun `busca acha um controle e abre a pagina dele, e voltar vai para a lista`() {
        show()
        compose.onNodeWithContentDescription("Buscar nos ajustes").performTextInput("colunas")
        compose.onNodeWithText("Colunas").performClick()
        compose.waitForIdle()
        assertEquals(SettingsPage.Look, page)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(null, page)
    }

    @Test
    fun `aparencia muda ao tocar`() {
        page = SettingsPage.Look
        show()
        compose.onNodeWithContentDescription("Azul").performClick()
        compose.onNodeWithText("5").performScrollTo().performClick()
        compose.onNodeWithText("Nomes dos apps").performScrollTo().performClick()
        assertEquals(HomeLook(accent = Accent.Blue, columns = 5, showLabels = false), look)
    }

    @Test
    fun `tela pede a permissao, e com ela mostra os controles`() {
        page = SettingsPage.Display
        show()
        compose.onNodeWithText("Permitir").performClick()
        assertEquals(listOf("escrever"), done)
        phone = PhoneState(canWrite = true)
        compose.onNodeWithContentDescription("Brilho").assertIsDisplayed()
    }

    @Test
    fun `silencioso e Nao perturbe pedem permissao antes`() {
        page = SettingsPage.Sound
        show()
        compose.onNodeWithText("Silencioso").performScrollTo().performClick()
        compose.onNodeWithText("Não perturbe").performScrollTo().performClick()
        assertEquals(listOf("silenciar", "silenciar"), done)
    }

    @Test
    fun `todas as paginas abrem`() {
        show()
        for (next in SettingsPage.entries) {
            page = next
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Voltar").assertIsDisplayed()
        }
    }
}
