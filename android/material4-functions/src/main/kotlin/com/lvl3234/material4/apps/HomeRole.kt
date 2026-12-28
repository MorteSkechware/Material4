package com.lvl3234.material4.apps

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/** Indica se este app é a tela inicial padrão do aparelho. */
fun Context.isDefaultHome(): Boolean {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    return packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == packageName
}

/** Pedido do sistema para virar a tela inicial. Abra com `startActivityForResult`. */
fun Context.requestHomeIntent(): Intent {
    if (Build.VERSION.SDK_INT >= 29) {
        val roles = getSystemService(RoleManager::class.java)
        if (roles.isRoleAvailable(RoleManager.ROLE_HOME)) return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }
    return Intent(Settings.ACTION_HOME_SETTINGS)
}
