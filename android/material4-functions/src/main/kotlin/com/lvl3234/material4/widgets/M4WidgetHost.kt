package com.lvl3234.material4.widgets

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.lvl3234.material4.ui.DockAppItem
import kotlin.math.abs

/**
 * Recebe os widgets do Android. Chame [startListening] e [stopListening] com a tela visível e escondida.
 *
 * @param hostId número que separa os widgets de uma tela dos de outra, no mesmo app.
 */
class M4WidgetHost(context: Context, hostId: Int = 4) : AppWidgetHost(context.applicationContext, hostId) {
    private val manager = AppWidgetManager.getInstance(context.applicationContext)

    /** null se o widget foi apagado ou se o app dele foi desinstalado. */
    fun info(widgetId: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(widgetId)

    /** Apaga os widgets que não estão em [used], como os de uma escolha que não chegou ao fim. */
    fun deleteUnused(used: Set<Int>) {
        if (Build.VERSION.SDK_INT >= 26) appWidgetIds.filter { it !in used }.forEach(::deleteAppWidgetId)
    }

    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        LongPressWidgetView(context)
}

/** Entrega os toques ao widget, mas segurar o dedo parado vale como toque longo da tela. */
private class LongPressWidgetView(context: Context) : AppWidgetHostView(context) {
    var onHold: () -> Unit = {}
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var held = false
    private val hold = Runnable { held = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onHold() }

    override fun setAppWidget(appWidgetId: Int, info: AppWidgetProviderInfo?) {
        super.setAppWidget(appWidgetId, info)
        setPadding(0, 0, 0, 0)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        follow(event)
        return held
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Chega aqui quando nada dentro do widget quis o toque.
        if (event.actionMasked != MotionEvent.ACTION_DOWN) follow(event)
        return true
    }

    private fun follow(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                held = false
                postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> if (abs(event.x - downX) > slop || abs(event.y - downY) > slop) removeCallbacks(hold)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(hold)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hold)
        super.onDetachedFromWindow()
    }
}

/** Widget já escolhido, no tamanho que recebe. Segurar o dedo chama [onLongClick]. */
@Composable
fun HostedWidget(host: M4WidgetHost, widgetId: Int, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val hold by rememberUpdatedState(onLongClick)
    BoxWithConstraints(modifier) {
        val width = maxWidth.value.toInt()
        val height = maxHeight.value.toInt()
        key(widgetId) {
            var view by remember { mutableStateOf<AppWidgetHostView?>(null) }
            AndroidView(
                factory = { context ->
                    host.createView(context, widgetId, host.info(widgetId)).also {
                        (it as? LongPressWidgetView)?.onHold = { hold() }
                        view = it
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Avisa o app do widget, para ele escolher o desenho que cabe.
            LaunchedEffect(view, width, height) {
                @Suppress("DEPRECATION")
                view?.updateAppWidgetSize(null, width, height, width, height)
            }
        }
    }
}

/** Widgets que um app oferece. */
class WidgetGroup(val app: DockAppItem, val providers: List<AppWidgetProviderInfo>)

/** Widgets de tela inicial dos [apps], na mesma ordem. Chame fora da thread principal. */
fun loadWidgetGroups(context: Context, apps: List<DockAppItem>): List<WidgetGroup> {
    val byPackage = AppWidgetManager.getInstance(context).installedProviders
        .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
        .groupBy { it.provider.packageName }
    return apps.mapNotNull { app -> byPackage[app.packageName]?.let { WidgetGroup(app, it) } }
}

/** Indica se o widget precisa abrir a tela de ajustes dele antes de aparecer. */
val AppWidgetProviderInfo.needsConfiguration: Boolean
    get() = configure != null && !(Build.VERSION.SDK_INT >= 28 && isReconfigurable &&
        widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0)

/** Indica se os ajustes do widget podem ser abertos de novo depois. */
val AppWidgetProviderInfo.isReconfigurable: Boolean
    get() = configure != null && Build.VERSION.SDK_INT >= 28 &&
        widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0
