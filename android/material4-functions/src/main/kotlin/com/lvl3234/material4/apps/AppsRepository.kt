package com.lvl3234.material4.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageInstaller
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.annotation.RequiresApi
import com.lvl3234.material4.ui.DockAppItem
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Instalação que outra loja ou app está fazendo agora. [progress] vai de 0 a 1. */
data class AppInstall(val packageName: String, val label: String, val icon: Bitmap?, val progress: Float)

/** Apps com ícone, atualizados quando algum é instalado, removido ou alterado. */
fun installedApps(context: Context, dispatcher: CoroutineDispatcher = Dispatchers.IO): Flow<List<DockAppItem>> = callbackFlow {
    val launcher = context.getSystemService(LauncherApps::class.java)
    val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) = changed()
        override fun onPackageRemoved(packageName: String, user: UserHandle) = changed()
        override fun onPackageChanged(packageName: String, user: UserHandle) = changed()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = changed()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = changed()
        private fun changed() { trySend(Unit) }
    }
    launcher.registerCallback(callback, Handler(Looper.getMainLooper()))
    trySend(Unit)
    awaitClose { launcher.unregisterCallback(callback) }
}.conflate().map { loadInstalledApps(context) }.flowOn(dispatcher)

/**
 * Instalações em andamento no aparelho. O Android só informa isso à tela inicial padrão, do Android 10 em diante;
 * nos outros casos a lista fica vazia.
 */
fun activeInstalls(context: Context): Flow<List<AppInstall>> =
    if (Build.VERSION.SDK_INT >= 29) installSessions(context) else flowOf(emptyList())

@RequiresApi(29)
private fun installSessions(context: Context): Flow<List<AppInstall>> = callbackFlow {
    val launcher = context.getSystemService(LauncherApps::class.java)
    fun publish() {
        // Deixar de ser a tela inicial padrão tira a permissão no meio do caminho.
        val sessions = runCatching { launcher.allPackageInstallerSessions }.getOrDefault(emptyList())
        trySend(sessions.filter { it.isActive }.mapNotNull(::toInstall))
    }
    val callback = object : PackageInstaller.SessionCallback() {
        override fun onCreated(sessionId: Int) = publish()
        override fun onBadgingChanged(sessionId: Int) = publish()
        override fun onActiveChanged(sessionId: Int, active: Boolean) = publish()
        override fun onProgressChanged(sessionId: Int, progress: Float) = publish()
        override fun onFinished(sessionId: Int, success: Boolean) = publish()
    }
    val main = Handler(Looper.getMainLooper())
    val registered = runCatching { launcher.registerPackageInstallerSessionCallback(Executor(main::post), callback) }.isSuccess
    publish()
    awaitClose { if (registered) launcher.unregisterPackageInstallerSessionCallback(callback) }
}.conflate()

private fun toInstall(session: PackageInstaller.SessionInfo): AppInstall? {
    val name = session.appPackageName ?: return null
    return AppInstall(name, session.appLabel?.toString() ?: name, session.appIcon, session.progress)
}
