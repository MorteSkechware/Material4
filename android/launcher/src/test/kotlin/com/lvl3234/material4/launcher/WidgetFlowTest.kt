package com.lvl3234.material4.launcher

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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

/** Escolha de um widget na atividade de verdade, com um app de clima instalado. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "pt-rBR-w360dp-h740dp-xhdpi")
class WidgetFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app: Application = RuntimeEnvironment.getApplication()
    private val widgets = shadowOf(AppWidgetManager.getInstance(app))

    @Before
    fun installWeather() {
        val main = ComponentName("app.clima", "app.clima.Main")
        val info = ActivityInfo().apply {
            packageName = main.packageName
            name = main.className
            nonLocalizedLabel = "Clima"
            applicationInfo = ApplicationInfo().apply { packageName = main.packageName; nonLocalizedLabel = "Clima" }
        }
        shadowOf(app.packageManager).run {
            addOrUpdateActivity(info)
            addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
        widgets.addInstalledProvider(AppWidgetProviderInfo().apply {
            provider = ComponentName("app.clima", "app.clima.Widget")
            widgetCategory = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN
            // No aparelho, é o sistema que preenche este campo interno.
            AppWidgetProviderInfo::class.java.getField("providerInfo").set(this, ActivityInfo(info).apply { nonLocalizedLabel = "Previsão" })
        })
    }

    private fun saved() = HomeStore(app).layout.value.widgets

    private fun pickWeather() {
        compose.onRoot().performTouchInput { longClick(Offset(width / 2f, height * 0.5f)) }
        compose.onNodeWithText("Adicionar widget").performClick()
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithText("Previsão").assertExists() }.isSuccess }
        compose.onNodeWithText("Previsão").performClick()
        compose.waitForIdle()
    }

    @Test
    fun `com permissao o widget entra na pilha`() {
        widgets.setAllowedToBindAppWidgets(true)
        ActivityScenario.launch(HomeActivity::class.java).use {
            pickWeather()
            assertEquals(1, saved().size)
        }
    }

    @Test
    fun `sem permissao o Android pergunta, e recusar nao deixa nada na tela`() {
        widgets.setAllowedToBindAppWidgets(false)
        ActivityScenario.launch(HomeActivity::class.java).use { scenario ->
            pickWeather()
            scenario.onActivity { activity ->
                val request = shadowOf(activity).nextStartedActivityForResult
                assertEquals(AppWidgetManager.ACTION_APPWIDGET_BIND, request.intent.action)
                shadowOf(activity).receiveResult(request.intent, Activity.RESULT_CANCELED, null)
            }
            assertEquals(emptyList<HomeWidget>(), saved())
        }
    }

    @Test
    fun `aceitar a pergunta do Android coloca o widget`() {
        widgets.setAllowedToBindAppWidgets(false)
        ActivityScenario.launch(HomeActivity::class.java).use { scenario ->
            pickWeather()
            scenario.onActivity { activity ->
                val request = shadowOf(activity).nextStartedActivityForResult.intent
                val id = request.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
                // No aparelho, a própria tela do Android liga o widget antes de responder.
                widgets.setAllowedToBindAppWidgets(true)
                AppWidgetManager.getInstance(app).bindAppWidgetIdIfAllowed(id, ComponentName("app.clima", "app.clima.Widget"))
                shadowOf(activity).receiveResult(request, Activity.RESULT_OK, null)
                assertEquals(listOf(id), saved().map { it.id })
            }
        }
    }
}
