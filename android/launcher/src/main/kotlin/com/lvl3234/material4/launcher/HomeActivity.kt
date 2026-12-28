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
        val pinned = PinnedApps(this) { essentialApps(this) }
        setContent {
            val tier by DevModeController.tierConfig.collectAsStateWithLifecycle()
            // null enquanto a primeira leitura não termina, para não mostrar "vazio" por engano.
            val apps by remember { installedApps(this) }.collectAsStateWithLifecycle(null)
            // Virar a tela inicial padrão libera o progresso das instalações, por isso a leitura recomeça.
            val installs by remember(isDefault) { activeInstalls(this) }.collectAsStateWithLifecycle(emptyList())
            val pins by pinned.packages.collectAsStateWithLifecycle()
            Material4Theme(tier) {
                HomeScreen(
                    apps = apps,
                    pinned = pins,
                    installs = installs,
                    isDefault = isDefault,
                    tierConfig = tier,
                    layer = layer,
                    onLayerChange = { layer = it },
                    actions = HomeActions(
                        open = { safely { openApp(it) } },
                        info = { safely { openAppInfo(it) } },
                        uninstall = { safely { requestUninstall(it) } },
                        togglePin = { pinned.toggle(it.packageName) },
                        setAsHome = { safely { askHome.launch(requestHomeIntent()) } }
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

    /** O botão Início, com a tela já aberta, fecha a lista e o dock. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        layer = HomeLayer.Home
    }

    /** O app pode ter sido removido ou desativado entre desenhar o ícone e o toque. */
    private fun safely(action: () -> Unit) {
        runCatching(action).onFailure { Toast.makeText(this, R.string.home_failed, Toast.LENGTH_SHORT).show() }
    }
}
