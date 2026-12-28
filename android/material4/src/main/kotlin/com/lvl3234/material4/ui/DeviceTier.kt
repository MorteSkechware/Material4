package com.lvl3234.material4.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** O que as peças podem desenhar neste aparelho sem pesar. */
data class DeviceTierConfig(
    val isLowSpec: Boolean,
    val enableBlur: Boolean,
    val enableDynamicShadows: Boolean,
    val maxVisibleDockItems: Int
) {
    companion object {
        /** Perfil reduzido com até 4 GB de RAM ou Android anterior ao 12. */
        fun of(ramMb: Int, sdkInt: Int): DeviceTierConfig {
            val lowSpec = ramMb <= 4096 || sdkInt < 31
            return DeviceTierConfig(
                isLowSpec = lowSpec,
                enableBlur = !lowSpec,
                enableDynamicShadows = !lowSpec,
                maxVisibleDockItems = if (lowSpec) 6 else 10
            )
        }

        fun detect(context: Context): DeviceTierConfig {
            val memory = ActivityManager.MemoryInfo()
            (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
            return of((memory.totalMem / (1024 * 1024)).toInt(), Build.VERSION.SDK_INT)
        }
    }
}

@Composable
fun rememberDeviceTier(): DeviceTierConfig {
    val context = LocalContext.current
    return remember(context) { DeviceTierConfig.detect(context) }
}
