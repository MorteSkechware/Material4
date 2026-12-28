package com.lvl3234.material4.dev

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.functions.R
import com.lvl3234.material4.state.DevModeController
import com.lvl3234.material4.ui.DeviceTierConfig
import com.lvl3234.material4.ui.M4Switch
import com.lvl3234.material4.ui.Material4Tokens

/** Inspetor em bottom sheet. Aparece só com o modo dev ativo e o inspetor aberto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevInspectorSheet(tierConfig: DeviceTierConfig) {
    val enabled by DevModeController.isEnabled.collectAsState()
    val open by DevModeController.inspectorSheetOpen.collectAsState()
    val tokenOverlay by DevModeController.tokenOverlay.collectAsState()
    if (!enabled || !open) return

    ModalBottomSheet(
        onDismissRequest = { DevModeController.setInspectorSheetOpen(false) },
        shape = Material4Tokens.SheetShape,
        containerColor = Material4Tokens.SurfaceContainer
    ) {
        DevInspectorContent(
            enabled, tierConfig, DevModeController::setEnabled, tokenOverlay, DevModeController::setTokenOverlay
        )
    }
}

@Composable
internal fun DevInspectorContent(
    enabled: Boolean,
    tierConfig: DeviceTierConfig,
    onEnabledChange: (Boolean) -> Unit,
    tokenOverlay: Boolean = false,
    onTokenOverlayChange: (Boolean) -> Unit = {}
) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
        Text(stringResource(R.string.m4_inspector_title), style = MaterialTheme.typography.titleLarge)
        SwitchRow(stringResource(R.string.m4_inspector_dev_mode), enabled, onEnabledChange)
        SwitchRow(stringResource(R.string.m4_inspector_tokens), tokenOverlay, onTokenOverlayChange)
        HorizontalDivider()

        val onOff = @Composable { on: Boolean -> stringResource(if (on) R.string.m4_on else R.string.m4_off) }
        val tierName = if (tierConfig.isLowSpec) R.string.m4_inspector_tier_low else R.string.m4_inspector_tier_full
        InfoRow(stringResource(R.string.m4_inspector_theme), Material4Tokens.ThemeName)
        InfoRow(stringResource(R.string.m4_inspector_tier), stringResource(tierName))
        InfoRow(stringResource(R.string.m4_inspector_blur), onOff(tierConfig.enableBlur))
        InfoRow(stringResource(R.string.m4_inspector_shadows), onOff(tierConfig.enableDynamicShadows))
        InfoRow(stringResource(R.string.m4_inspector_dock_items), tierConfig.maxVisibleDockItems.toString())
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
        M4Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}
