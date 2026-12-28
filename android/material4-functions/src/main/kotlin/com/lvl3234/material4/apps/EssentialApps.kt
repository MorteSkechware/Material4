package com.lvl3234.material4.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/** Pacotes de telefone, mensagens, navegador e câmera que o aparelho usa por padrão, nessa ordem. */
fun essentialApps(context: Context): List<String> = listOf(
    Intent(Intent.ACTION_DIAL),
    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
    Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
    Intent(MediaStore.ACTION_IMAGE_CAPTURE)
).mapNotNull {
    context.packageManager.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
}.filter { context.packageManager.getLaunchIntentForPackage(it) != null }.distinct()

/** Categoria que o Android dá a todos os [packages], como “Jogos”, ou null se eles forem de tipos diferentes. */
fun sharedCategory(context: Context, packages: List<String>): String? {
    if (Build.VERSION.SDK_INT < 26) return null
    val categories = packages.map { name ->
        runCatching { context.packageManager.getApplicationInfo(name, 0).category }.getOrDefault(ApplicationInfo.CATEGORY_UNDEFINED)
    }
    return categories.distinct().singleOrNull()?.let { ApplicationInfo.getCategoryTitle(context, it)?.toString() }
}
