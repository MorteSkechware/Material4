package com.lvl3234.material4.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
