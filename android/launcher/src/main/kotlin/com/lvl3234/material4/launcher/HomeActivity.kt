package com.lvl3234.material4.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lvl3234.material4.apps.AppIcon
import com.lvl3234.material4.apps.activeInstalls
import com.lvl3234.material4.apps.essentialApps
import com.lvl3234.material4.apps.installedApps
import com.lvl3234.material4.apps.isDefaultHome
import com.lvl3234.material4.apps.openApp
import com.lvl3234.material4.apps.openAppInfo
import com.lvl3234.material4.apps.requestHomeIntent
import com.lvl3234.material4.apps.requestUninstall
import com.lvl3234.material4.apps.sharedCategory
import com.lvl3234.material4.dev.DevInspectorSheet
import com.lvl3234.material4.dev.TokenOverlay
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.ui.Material4Theme

class HomeActivity : ComponentActivity() {
    private var isDefault by mutableStateOf(true)
    private var layer by mutableStateOf(HomeLayer.Home)
    private val askHome = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { isDefault = isDefaultHome() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DevModeController.init(this)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        val store = HomeStore(this) { essentialApps(this) }
        setContent {
            val tier by DevModeController.tierConfig.collectAsStateWithLifecycle()
            // null enquanto a primeira leitura não termina, para não mostrar "vazio" por engano.
            val apps by remember { installedApps(this) }.collectAsStateWithLifecycle(null)
            // Virar a tela inicial padrão libera o progresso das instalações, por isso a leitura recomeça.
            val installs by remember(isDefault) { activeInstalls(this) }.collectAsStateWithLifecycle(emptyList())
            val saved by store.layout.collectAsStateWithLifecycle()
            // Quem foi desinstalado sai da tela, e de vez na próxima mudança que a pessoa fizer.
            val layout = remember(apps, saved) {
                val installed = apps.orEmpty().mapTo(HashSet()) { it.packageName }
                saved.filterPackages { it in installed }
            }
            Material4Theme(tier) {
                HomeScreen(
                    apps = apps,
                    layout = layout,
                    onLayoutChange = store::save,
                    installs = installs,
                    isDefault = isDefault,
                    tierConfig = tier,
                    layer = layer,
                    onLayerChange = { layer = it },
                    actions = HomeActions(
                        open = { safely { openApp(it) } },
                        info = { safely { openAppInfo(it) } },
                        uninstall = { safely { requestUninstall(it) } },
                        togglePin = { app ->
                            val next = if (app.packageName in layout.packages) layout.remove(app.packageName) else layout.add(app.packageName)
                            if (next != null) store.save(next) else toast(R.string.home_full)
                        },
                        setAsHome = { safely { askHome.launch(requestHomeIntent()) } },
                        showFull = { toast(R.string.home_full) },
                        nameFolder = { sharedCategory(this, it) ?: getString(R.string.home_folder) }
                    ),
                    icon = { AppIcon(it) }
                )
                TokenOverlay()
                DevInspectorSheet(tier)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDefault = isDefaultHome()
    }

    /** O botão Início, com a tela já aberta, fecha a lista, a pasta e o dock. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        layer = HomeLayer.Home
    }

    /** O app pode ter sido removido ou desativado entre desenhar o ícone e o toque. */
    private fun safely(action: () -> Unit) {
        runCatching(action).onFailure { toast(R.string.home_failed) }
    }

    private fun toast(@StringRes text: Int) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
