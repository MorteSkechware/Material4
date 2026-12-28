package com.lvl3234.material4.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lvl3234.material4.ui.Material4Tokens
import com.lvl3234.material4.ui.m4Shape

private const val MaxNameLength = 24

/**
 * Pasta aberta no meio da tela. O nome pode ser editado ali mesmo, e tocar fora fecha.
 *
 * @param startRenaming já abre com o nome selecionado, pronto para digitar outro.
 */
@Composable
internal fun FolderPanel(
    folder: HomeFolder,
    iconSize: Dp,
    startRenaming: Boolean,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit,
    app: @Composable (packageName: String, iconSize: Dp) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(null, indication = null, onClickLabel = stringResource(R.string.home_folder_close), onClick = onDismiss)
            .safeDrawingPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            // Sem ação: só impede que um toque dentro da pasta a feche.
            modifier = Modifier.widthIn(max = 640.dp).clickable(null, indication = null) {},
            shape = m4Shape(36.dp),
            color = Material4Tokens.SurfaceContainer.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FolderName(folder, startRenaming, onRename)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(HomeColumns),
                    modifier = Modifier.heightIn(max = 480.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    items(folder.packages, key = { it }) { name ->
                        Box(Modifier.animateItem(), contentAlignment = Alignment.Center) { app(name, iconSize * 0.9f) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderName(folder: HomeFolder, startRenaming: Boolean, onRename: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val label = stringResource(R.string.home_folder_name)
    var text by remember(folder.id) {
        mutableStateOf(TextFieldValue(folder.name, if (startRenaming) TextRange(0, folder.name.length) else TextRange(folder.name.length)))
    }
    LaunchedEffect(folder.id) { if (startRenaming) focus.requestFocus() }
    BasicTextField(
        value = text,
        onValueChange = { next ->
            if (next.text.length <= MaxNameLength) {
                val renamed = next.text != text.text
                text = next
                // Em branco, a pasta fica com o último nome.
                if (renamed && next.text.isNotBlank()) onRename(next.text.trim())
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .semantics { contentDescription = label }
            .padding(horizontal = 24.dp, vertical = 20.dp),
        singleLine = true,
        textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
    )
}
