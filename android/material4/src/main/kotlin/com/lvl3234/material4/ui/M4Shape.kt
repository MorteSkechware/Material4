package com.lvl3234.material4.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Forma do Material 4: cantos iguais, com curva contínua. O lado reto entra na curva aos poucos, sem a
 * quebra de um canto de raio comum. Com raio de metade da altura ou mais, vira uma pílula.
 */
fun m4Shape(radius: Dp): Shape = SmoothShape(radius)

/** Cantos totalmente redondos, para botões e barras. */
val M4Pill: Shape = SmoothShape(999.dp)

private data class SmoothShape(val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val half = size.minDimension / 2f
        val r = with(density) { radius.toPx() }.coerceIn(0f, half)
        // A curva começa antes do raio, mas passa pelo mesmo ponto na diagonal.
        val start = minOf(r * 1.5f, half)
        val handle = (r * 2.343f - start) / 3f
        val (w, h) = size
        return Outline.Generic(Path().apply {
            moveTo(start, 0f)
            lineTo(w - start, 0f)
            cubicTo(w - handle, 0f, w, handle, w, start)
            lineTo(w, h - start)
            cubicTo(w, h - handle, w - handle, h, w - start, h)
            lineTo(start, h)
            cubicTo(handle, h, 0f, h - handle, 0f, h - start)
            lineTo(0f, start)
            cubicTo(0f, handle, handle, 0f, start, 0f)
            close()
        })
    }
}
