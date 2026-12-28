package com.lvl3234.material4.phone

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings

/** Dados do aparelho para a tela "Sobre". Espaço e memória em bytes. */
data class DeviceInfo(
    val name: String,
    val model: String,
    val android: String,
    val sdk: Int,
    val securityPatch: String?,
    val storageTotal: Long,
    val storageFree: Long,
    val ramTotal: Long,
    val ramFree: Long
) {
    val storageUsed get() = 1f - storageFree / storageTotal.coerceAtLeast(1).toFloat()
    val ramUsed get() = 1f - ramFree / ramTotal.coerceAtLeast(1).toFloat()

    companion object {
        /** Lê o disco: chame fora da thread principal. */
        fun read(context: Context): DeviceInfo {
            val memory = ActivityManager.MemoryInfo()
            context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
            val disk = StatFs(Environment.getDataDirectory().path)
            val given = Settings.Global.getString(context.contentResolver, "device_name")
            return DeviceInfo(
                name = given?.takeIf { it.isNotBlank() } ?: Build.MODEL,
                model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                android = Build.VERSION.RELEASE,
                sdk = Build.VERSION.SDK_INT,
                securityPatch = Build.VERSION.SECURITY_PATCH.takeIf { !it.isNullOrBlank() },
                storageTotal = disk.totalBytes,
                storageFree = disk.availableBytes,
                ramTotal = memory.totalMem,
                ramFree = memory.availMem
            )
        }
    }
}
