package com.lvl3234.material4.apps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.lvl3234.material4.ui.DockAppItem
import com.lvl3234.material4.ui.Material4Tokens

/** Apps que o usuário pode abrir, em ordem alfabética. Chame fora da thread principal. */
fun loadInstalledApps(context: Context): List<DockAppItem> {
    val manager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return manager.queryIntentActivities(launcher, 0)
        .map { DockAppItem(it.activityInfo.packageName, it.loadLabel(manager).toString()) }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

/** Só os apps de [packages], nessa ordem. Vazio devolve todos; pacotes não instalados são ignorados. */
fun List<DockAppItem>.pick(packages: List<String>): List<DockAppItem> =
    if (packages.isEmpty()) this else packages.mapNotNull { name -> find { it.packageName == name } }

fun Context.openApp(app: DockAppItem) {
    packageManager.getLaunchIntentForPackage(app.packageName)?.let(::startActivity)
}

/** Tela do sistema com os detalhes do app, onde também dá para desinstalar. */
fun Context.openAppInfo(app: DockAppItem) =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null)))

/**
 * Abre a confirmação do sistema para desinstalar o app.
 * O app que chama precisa declarar a permissão `REQUEST_DELETE_PACKAGES`.
 */
fun Context.requestUninstall(app: DockAppItem) =
    startActivity(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null)))

/**
 * Ícone quadrado e sem recorte, para quem desenha aplicar a sua forma, ou null se o app foi removido.
 * Ícones adaptáveis preenchem todo o espaço. Os antigos também, se já forem quadrados; os de forma livre ficam
 * menores, sobre um fundo do tema.
 */
fun loadAppIcon(context: Context, packageName: String, sizePx: Int): ImageBitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(packageName)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (Build.VERSION.SDK_INT >= 26 && drawable is AdaptiveIconDrawable) {
        // As camadas têm 108 dp, e só os 72 dp do centro aparecem.
        val bleed = sizePx / 4
        listOfNotNull(drawable.background, drawable.foreground).forEach { it.drawIn(canvas, -bleed, sizePx + bleed) }
    } else {
        drawable.drawIn(canvas, 0, sizePx)
        if (!bitmap.fillsSquare()) {
            canvas.drawColor(Material4Tokens.SurfaceElevated.toArgb())
            val margin = sizePx / 8
            drawable.drawIn(canvas, margin, sizePx - margin)
        }
    }
    bitmap.asImageBitmap()
}.getOrNull()

private fun Drawable.drawIn(canvas: Canvas, start: Int, end: Int) {
    setBounds(start, start, end, end)
    draw(canvas)
}

/** Olha perto dos cantos, já dentro da curva que a forma do Material 4 vai recortar. */
private fun Bitmap.fillsSquare(): Boolean {
    val near = width / 12
    val far = width - 1 - near
    return listOf(near to near, far to near, near to far, far to far).all { (x, y) -> Color.alpha(getPixel(x, y)) > 200 }
}
