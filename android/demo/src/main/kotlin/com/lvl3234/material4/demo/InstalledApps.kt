package com.lvl3234.material4.demo

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.lvl3234.material4.ui.DockAppItem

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

/** Ícone no tamanho em que será desenhado, ou null se o app foi removido. */
fun loadAppIcon(context: Context, packageName: String, sizePx: Int): ImageBitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(packageName)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(Canvas(bitmap))
    bitmap.asImageBitmap()
}.getOrNull()
