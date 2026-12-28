package com.lvl3234.material4

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.lvl3234.material4.dev.DevInspectorSheet
import com.lvl3234.material4.dev.TokenOverlay
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.ui.Material4Theme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class DevScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @After
    fun reset() = DevModeController.setEnabled(false)

    @Test
    fun `painel mostra as cores do tema`() {
        DevModeController.setEnabled(true)
        DevModeController.setTokenOverlay(true)
        compose.setContent { Material4Theme { TokenOverlay() } }
        compose.onNodeWithText("#2EE6A6").assertIsDisplayed()
        compose.onNodeWithText("SurfaceContainer").assertIsDisplayed()
    }

    @Test
    fun `inspetor aparece so com o modo dev ativo`() {
        val tier = DevModeController.detectDeviceTier(8192, 35)
        compose.setContent { Material4Theme { DevInspectorSheet(tier) } }
        compose.onNodeWithText("Inspetor do Material 4").assertDoesNotExist()

        DevModeController.setEnabled(true)
        DevModeController.setInspectorSheetOpen(true)
        compose.onNodeWithText("Inspetor do Material 4").assertIsDisplayed()

        compose.onNodeWithText("Modo dev").performClick()
        compose.onNodeWithText("Inspetor do Material 4").assertDoesNotExist()
    }
}
