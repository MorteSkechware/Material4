package com.lvl3234.material4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Campo de texto. Ao entrar nele, o nome sobe e o contorno acende dando a volta na peça.
 *
 * @param error mensagem que deixa o campo vermelho. Aparece no lugar de [helper].
 */
@Composable
fun M4TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val accent = if (error != null) colors.errorText else colors.primary
    val lit = animateFloatAsState(if (focused || error != null) 1f else 0f, Material4Tokens.effects(), label = "m4_field_rim")
    val raised by animateFloatAsState(if (focused || value.isNotEmpty()) 1f else 0f, Material4Tokens.effects(), label = "m4_field_label")
    val pivot = TransformOrigin(if (LocalLayoutDirection.current == LayoutDirection.Ltr) 0f else 1f, 0f)
    val contour = remember(lit) { Lit { progress(lit.value, it) } }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                if (error != null) error(error)
            },
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(accent),
            interactionSource = interactions,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions
        ) { field ->
            Box(
                Modifier
                    .neonBody(m4Shape(20.dp), colors.surfaceContainerHigh, accent, accent, rimWidth = 2.dp, lit = contour)
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    label,
                    Modifier.padding(top = 19.dp).graphicsLayer {
                        val scale = 1f - 0.25f * raised
                        transformOrigin = pivot
                        scaleX = scale
                        scaleY = scale
                        translationY = -10.dp.toPx() * raised
                    }.clearAndSetSemantics {},
                    color = if (focused || error != null) accent else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1
                )
                Box(Modifier.padding(top = 27.dp, bottom = 9.dp)) { field() }
            }
        }
        (error ?: helper)?.let {
            Text(
                it, Modifier.padding(horizontal = 20.dp),
                color = if (error != null) colors.errorText else colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
