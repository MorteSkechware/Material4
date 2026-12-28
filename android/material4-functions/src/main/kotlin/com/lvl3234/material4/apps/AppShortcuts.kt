package com.lvl3234.material4.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.map

/** Atalho que um app oferece, como "Nova mensagem". */
class AppShortcut(val id: String, val packageName: String, val label: String, val icon: ImageBitmap?)

/**
 * Até [limit] atalhos do app, na ordem que ele definiu. O Android só os mostra à tela inicial padrão;
 * nos outros casos a lista fica vazia. Chame fora da thread principal.
 */
fun loadShortcuts(context: Context, packageName: String, limit: Int = 3): List<AppShortcut> {
    if (Build.VERSION.SDK_INT < 25) return emptyList()
    return runCatching {
        val launcher = context.getSystemService(LauncherApps::class.java)
        if (!launcher.hasShortcutHostPermission()) return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(packageName)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC)
        launcher.getShortcuts(query, Process.myUserHandle()).orEmpty()
            .filter { it.isEnabled }
            // Os fixos do app vêm antes dos que mudam com o uso.
            .sortedWith(compareBy({ !it.isDeclaredInManifest }, { it.rank }))
            .take(limit)
            .map { shortcut ->
                val icon = runCatching { launcher.getShortcutIconDrawable(shortcut, 0)?.toBitmap(72, 72)?.asImageBitmap() }.getOrNull()
                AppShortcut(shortcut.id, packageName, (shortcut.shortLabel ?: shortcut.longLabel ?: shortcut.id).toString(), icon)
            }
    }.getOrDefault(emptyList())
}

fun Context.openShortcut(shortcut: AppShortcut) {
    if (Build.VERSION.SDK_INT < 25) return
    getSystemService(LauncherApps::class.java).startShortcut(shortcut.packageName, shortcut.id, null, null, Process.myUserHandle())
}
