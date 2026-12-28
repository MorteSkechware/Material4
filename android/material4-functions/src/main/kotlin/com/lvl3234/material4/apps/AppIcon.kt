package com.lvl3234.material4.apps

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.m4Shape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Ícones já lidos, para rolar uma lista sem ler tudo de novo. */
private val Cache = LruCache<String, ImageBitmap>(200)

/**
 * Ícone do app no recorte do Material 4, igual para todos. Ocupa todo o espaço recebido, que deve ser quadrado.
 * [corner] é o raio dos cantos, em parte da largura.
 */
@Composable
fun AppIcon(app: DockAppItem, modifier: Modifier = Modifier, corner: Float = 0.29f) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 80.dp.roundToPx() }
    val bitmap by produceState(Cache[app.packageName], app.packageName) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { loadAppIcon(context, app.packageName, sizePx) }
                ?.also { Cache.put(app.packageName, it) }
        }
    }
    BoxWithConstraints(modifier) {
        bitmap?.let { Image(it, contentDescription = null, Modifier.fillMaxSize().clip(m4Shape(maxWidth * corner))) }
    }
}
