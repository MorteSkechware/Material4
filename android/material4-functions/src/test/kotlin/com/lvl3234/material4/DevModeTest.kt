package com.lvl3234.material4

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.state.UpgradeState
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
        DevModeController.setDockPackages(emptyList())
        DevModeController.startUninstall()
        DevModeController.finishUpgrade()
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
    fun `painel de cores depende do modo dev`() {
        DevModeController.setTokenOverlay(true)
        assertFalse(DevModeController.tokenOverlay.value)
        DevModeController.setEnabled(true)
        DevModeController.setTokenOverlay(true)
        assertTrue(DevModeController.tokenOverlay.value)
        DevModeController.setEnabled(false)
        assertFalse(DevModeController.tokenOverlay.value)
    }

    @Test
    fun `progresso fica entre 0 e 1 e o dock nao repete apps`() {
        DevModeController.startUpgrade()
        assertEquals(UpgradeState(isUpgrading = true, progress = null), DevModeController.upgrade.value)
        DevModeController.setUpgradeProgress(1.7f)
        assertEquals(UpgradeState(isUpgrading = true, progress = 1f), DevModeController.upgrade.value)
        DevModeController.finishUpgrade()
        assertEquals(UpgradeState(isUpgrading = false, progress = 1f), DevModeController.upgrade.value)

        DevModeController.startUninstall()
        DevModeController.setUpgradeProgress(0.3f)
        assertEquals(UpgradeState(isUninstalling = true, progress = 0.3f), DevModeController.upgrade.value)
        DevModeController.finishUpgrade()
        assertEquals(UpgradeState(), DevModeController.upgrade.value)

        DevModeController.setDockPackages(listOf("a.pkg", "a.pkg", "b.pkg"))
        assertEquals(listOf("a.pkg", "b.pkg"), DevModeController.dockPackages.value)
    }

    @Test
    fun `progresso invalido nao quebra o estado`() {
        DevModeController.setUpgradeProgress(-0.5f)
        assertEquals(0f, DevModeController.upgrade.value.progress)
        DevModeController.setUpgradeProgress(Float.NaN)
        assertEquals("NaN conta como porcentagem desconhecida", null, DevModeController.upgrade.value.progress)
        DevModeController.finishUpgrade()
        assertEquals(UpgradeState(), DevModeController.upgrade.value)
    }

    @Test
    fun `upgrade depois de uma desinstalacao interrompida volta a ser upgrade`() {
        DevModeController.startUninstall()
        DevModeController.setUpgradeProgress(0.5f)
        DevModeController.startUpgrade()
        DevModeController.setUpgradeProgress(0.2f)
        assertEquals(UpgradeState(isUpgrading = true, progress = 0.2f), DevModeController.upgrade.value)
        DevModeController.finishUpgrade()
        DevModeController.finishUpgrade()
        assertEquals("encerrar duas vezes não muda nada", UpgradeState(progress = 0.2f), DevModeController.upgrade.value)
    }

    @Test
    fun `limite do perfil reduzido e exato`() {
        assertTrue(DevModeController.detectDeviceTier(4096, 31).isLowSpec)
        assertFalse(DevModeController.detectDeviceTier(4097, 31).isLowSpec)
        assertEquals(6, DevModeController.detectDeviceTier(0, 24).maxVisibleDockItems)
    }

    @Test
    fun `desligar o modo dev mantem o dock aberto`() {
        DevModeController.setEnabled(true)
        DevModeController.setRotaryDockOpen(true)
        DevModeController.setEnabled(false)
        assertTrue(DevModeController.rotaryDockOpen.value)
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
    fun `tile do manifesto aponta para a classe certa`() {
        val context: Context = RuntimeEnvironment.getApplication()
        val service = context.packageManager.getServiceInfo(ComponentName(context, DevModeTileService::class.java), 0)
        assertEquals(DevModeTileService::class.java.name, service.name)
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
