package com.lvl3234.material4

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import com.lvl3234.material4.apps.loadAppIcon
import com.lvl3234.material4.ui.Material4Tokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class AppIconTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    /** Cores do canto e do centro do ícone já carregado. */
    private fun load(icon: Drawable): Pair<Int, Int> {
        shadowOf(context.packageManager).setApplicationIcon(context.packageName, icon)
        val bitmap = loadAppIcon(context, context.packageName, 96)!!.asAndroidBitmap()
        return bitmap.getPixel(1, 1) to bitmap.getPixel(48, 48)
    }

    @Test
    fun `icone adaptavel e icone quadrado preenchem todo o espaco`() {
        val dot = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) }
        assertEquals(Color.RED, load(AdaptiveIconDrawable(ColorDrawable(Color.RED), ColorDrawable(Color.TRANSPARENT))).first)
        assertEquals(Color.WHITE, load(AdaptiveIconDrawable(ColorDrawable(Color.RED), dot)).second)
        assertEquals(Color.BLUE to Color.BLUE, load(ColorDrawable(Color.BLUE)))
    }

    @Test
    fun `icone de forma livre fica sobre o fundo do tema`() {
        val circle = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.GREEN) }
        assertEquals(Material4Tokens.SurfaceElevated.toArgb() to Color.GREEN, load(circle))
    }

    @Test
    fun `app removido nao tem icone`() = assertNull(loadAppIcon(context, "app.que.nao.existe", 96))
}
