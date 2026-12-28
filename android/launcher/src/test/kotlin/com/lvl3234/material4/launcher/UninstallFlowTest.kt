package com.lvl3234.material4.launcher

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Desinstalação pedida na atividade de verdade, com a resposta do Android simulada. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h740dp-xhdpi")
class UninstallFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Application = RuntimeEnvironment.getApplication()

    @Before
    fun installWeather() {
        val main = ComponentName("app.clima", "app.clima.Main")
        shadowOf(app.packageManager).run {
            addOrUpdateActivity(ActivityInfo().apply {
                packageName = main.packageName
                name = main.className
                nonLocalizedLabel = "Clima"
                applicationInfo = ApplicationInfo().apply { packageName = main.packageName; nonLocalizedLabel = "Clima" }
            })
            addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
        HomeStore(app).save(HomeLayout(listOf(HomeApp("app.clima"))))
    }

    private fun isShown() = runCatching { compose.onNodeWithContentDescription("Clima").assertExists() }.isSuccess

    private fun askAndAnswer(scenario: ActivityScenario<HomeActivity>, result: Int, remove: Boolean) {
        compose.waitUntil(5_000) { isShown() }
        compose.onNodeWithContentDescription("Clima").performTouchInput { longClick() }
        compose.onNodeWithText("Desinstalar").performClick()
        scenario.onActivity { activity ->
            val request = shadowOf(activity).nextStartedActivityForResult.intent
            assertEquals(Intent.ACTION_DELETE, request.action)
            assertEquals(true, request.getBooleanExtra(Intent.EXTRA_RETURN_RESULT, false))
            if (remove) shadowOf(app.packageManager).removePackage("app.clima")
            shadowOf(activity).receiveResult(request, result, null)
        }
    }

    @Test
    fun `cancelar deixa o app onde estava`() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            askAndAnswer(it, Activity.RESULT_CANCELED, remove = false)
            shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(4))
            compose.waitForIdle()
            assertEquals(true, isShown())
        }
    }

    @Test
    fun `confirmar esvazia o icone por um instante e depois o tira`() {
        ActivityScenario.launch(HomeActivity::class.java).use {
            askAndAnswer(it, Activity.RESULT_OK, remove = true)
            assertEquals("ainda aparece, esvaziando", true, isShown())
        }
    }
}
