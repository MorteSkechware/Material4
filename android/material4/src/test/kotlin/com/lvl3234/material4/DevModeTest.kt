package com.lvl3234.material4

import android.content.Context
import android.service.quicksettings.Tile
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.systemui.DevModeTileService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 35])
class DevModeTest {
    @After
    fun reset() {
        DevModeController.setEnabled(false)
        DevModeController.setRotaryDockOpen(false)
    }

    @Test
    fun `inspetor so abre com o modo dev ativo e fecha com ele`() {
        DevModeController.setInspectorSheetOpen(true)
        assertFalse(DevModeController.inspectorSheetOpen.value)

        DevModeController.setEnabled(true)
        DevModeController.setInspectorSheetOpen(true)
        assertTrue(DevModeController.inspectorSheetOpen.value)

        DevModeController.setEnabled(false)
        assertFalse(DevModeController.inspectorSheetOpen.value)
    }

    @Test
    fun `perfil do aparelho segue memoria e versao`() {
        assertTrue(DevModeController.detectDeviceTier(4096, 35).isLowSpec)
        assertTrue(DevModeController.detectDeviceTier(8192, 30).isLowSpec)
        val full = DevModeController.detectDeviceTier(8192, 31)
        assertFalse(full.isLowSpec)
        assertTrue(full.enableBlur && full.enableDynamicShadows)
        assertEquals(10, full.maxVisibleDockItems)
        assertEquals(full, DevModeController.tierConfig.value)
    }

    @Test
    fun `tile alterna o modo dev, acompanha o app e salva o estado`() {
        val service = Robolectric.buildService(DevModeTileService::class.java).create().get()
        service.onStartListening()
        assertEquals(Tile.STATE_INACTIVE, service.qsTile.state)

        service.onClick()
        assertTrue(DevModeController.isEnabled.value)
        assertTrue(DevModeController.inspectorSheetOpen.value)
        assertEquals(Tile.STATE_ACTIVE, service.qsTile.state)

        DevModeController.setEnabled(false)
        assertEquals(Tile.STATE_INACTIVE, service.qsTile.state)
        service.onStopListening()
    }

    @Test
    fun `estado salvo e restaurado quando o processo reinicia`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val prefs = DevModeController::class.java.getDeclaredField("prefs").apply { isAccessible = true }
        prefs.set(DevModeController, null)
        DevModeController.init(context)
        DevModeController.setEnabled(true)

        // Simula um processo novo: memória zerada, preferências mantidas.
        prefs.set(DevModeController, null)
        DevModeController.setEnabled(false)
        DevModeController.init(context)
        assertTrue(DevModeController.isEnabled.value)
    }
}
