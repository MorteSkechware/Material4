package com.lvl3234.material4.phone

import android.app.Activity
import android.app.Application
import android.app.Notification
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Process
import android.provider.Settings
import android.service.notification.StatusBarNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 35])
class PhoneTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    @Test
    fun `brilho vai de 1 a 255 e volta ao mesmo ponto do controle`() {
        assertEquals(1, levelToBrightness(0f))
        assertEquals(255, levelToBrightness(1f))
        for (step in 1..10) assertEquals(step / 10f, brightnessToLevel(levelToBrightness(step / 10f)), 0.03f)
    }

    @Test
    fun `volume muda, e o toque nao zera sem permissao`() {
        val controls = PhoneControls(app)
        assertTrue(controls.setVolume(PhoneVolume.Media, 1f))
        assertEquals(1f, controls.state.value.volumes.getValue(PhoneVolume.Media), 0.01f)
        controls.setVolume(PhoneVolume.Ring, 0f)
        assertEquals(1, app.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_RING))
        assertFalse("sem permissão nada muda", controls.setDoNotDisturb(true))
    }

    @Test
    fun `acompanhar e parar pode ser repetido`() {
        val controls = PhoneControls(app)
        repeat(2) { controls.start(); controls.start(); controls.stop(); controls.stop() }
    }

    @Test
    fun `pagina do sistema usa a proxima opcao quando o aparelho nao tem a primeira`() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        assertTrue(SystemPage.Bluetooth.open(activity))
        assertEquals(Settings.ACTION_BLUETOOTH_SETTINGS, shadowOf(activity).nextStartedActivity.action)

        shadowOf(app).checkActivities(true)
        assertFalse(SystemPage.Airplane.open(activity))
        val fallback = ComponentName("android", "Wireless")
        shadowOf(app.packageManager).run {
            addActivityIfNotPresent(fallback)
            addIntentFilterForActivity(fallback, IntentFilter(Settings.ACTION_WIRELESS_SETTINGS).apply { addCategory(Intent.CATEGORY_DEFAULT) })
        }
        assertTrue(SystemPage.Airplane.open(activity))
        assertEquals(Settings.ACTION_WIRELESS_SETTINGS, shadowOf(activity).nextStartedActivity.action)
    }

    private fun posted(id: Int, pkg: String, title: String?, time: Long, group: String? = null, summary: Boolean = false): StatusBarNotification {
        @Suppress("DEPRECATION")
        val notification = Notification.Builder(app).setContentTitle(title).setContentText("texto").setGroup(group).setGroupSummary(summary).build()
        @Suppress("DEPRECATION")
        return StatusBarNotification(pkg, pkg, id, null, 10_000, 0, 0, notification, Process.myUserHandle(), time)
    }

    @Test
    fun `lista mostra as mais novas primeiro, sem resumo de grupo nem as do proprio app`() {
        val items = toPhoneNotifications(
            listOf(
                posted(1, "chat", "Ana", 1, "g"), posted(2, "chat", "2 conversas", 3, "g", summary = true),
                posted(3, "correio", "Só o resumo", 2, "h", summary = true), posted(4, "eu", "Minha", 9), posted(5, "loja", null, 4)
            ),
            ownPackage = "eu"
        )
        assertEquals(listOf("texto", "Só o resumo", "Ana"), items.map { it.title })
        assertEquals("sem título, o texto não se repete", "", items.first().body)
    }
}
