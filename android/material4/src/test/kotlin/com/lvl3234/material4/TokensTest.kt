package com.lvl3234.material4.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TokensTest {
    private val json = JSONObject(File(System.getProperty("material4.tokens")!!).readText())

    @Test
    fun `cores e movimento iguais ao JSON`() {
        val colors = json.getJSONObject("color")
        val expected = mapOf(
            "surface" to Material4Tokens.Surface,
            "surface_container" to Material4Tokens.SurfaceContainer,
            "surface_elevated" to Material4Tokens.SurfaceElevated,
            "primary" to Material4Tokens.Primary,
            "secondary" to Material4Tokens.Secondary,
            "error" to Material4Tokens.Error,
            "outline" to Material4Tokens.Outline
        )
        assertEquals(expected.keys, colors.keys().asSequence().toSet())
        expected.forEach { (name, color) ->
            assertEquals(name, Color(android.graphics.Color.parseColor(colors.getString(name))), color)
        }
        assertEquals(json.getString("theme"), Material4Tokens.ThemeName)
        val damping = json.getJSONObject("motion").getDouble("rotary_damping")
        assertEquals(damping, Material4Tokens.RotaryDamping.toDouble(), 1e-6)
    }

    @Test
    fun `textos tem contraste minimo definido no JSON`() {
        val minimum = json.getJSONObject("accessibility").getDouble("min_contrast_ratio").toFloat()
        val surfaces = with(Material4Tokens) { listOf(Surface, SurfaceContainer, SurfaceElevated) }
        surfaces.forEach {
            assertTrue(contrast(TextPrimary, it) >= minimum)
            assertTrue(contrast(TextSecondary, it) >= minimum)
        }
        with(Material4Tokens) { listOf(Surface, SurfaceContainer) }.forEach { assertTrue(contrast(Material4Tokens.Error, it) >= minimum) }
        assertTrue(contrast(OnError, Material4Tokens.Error) >= minimum)
        assertTrue(contrast(OnPrimary, Material4Tokens.Primary) >= minimum)
        assertTrue(contrast(OnSecondary, Material4Tokens.Secondary) >= minimum)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
        return (high + 0.05f) / (low + 0.05f)
    }
}
