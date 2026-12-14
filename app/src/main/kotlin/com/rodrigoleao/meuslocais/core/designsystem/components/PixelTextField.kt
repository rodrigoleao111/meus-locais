package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

/**
 * Campo de texto no estilo do app: rótulo em fonte pixel acima, caixa rebaixada com borda e
 * mensagem de erro abaixo. O texto digitado usa a fonte do sistema, que lê melhor.
 *
 * @param trailing conteúdo à direita da caixa (ex.: botão de limpar).
 */
@Composable
fun PixelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 3,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = PixelTheme.colors
    val hasError = errorText != null

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PixelText(label.uppercase(), style = PixelTheme.type.heading, color = colors.title)

        PixelSurface(
            modifier = Modifier.fillMaxWidth(),
            fill = colors.inputFill,
            border = if (hasError) colors.danger else colors.panelBorder,
            borderWidth = 3.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { if (hasError) error(errorText.orEmpty()) },
                    textStyle = PixelTheme.type.body.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (value.isEmpty() && placeholder != null) {
                                PixelText(placeholder, color = colors.textSecondary, maxLines = 1)
                            }
                            inner()
                        }
                    },
                )
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp))
                    trailing()
                }
            }
        }

        if (errorText != null) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelSprite(GlyphArt.WARNING, width = 14.dp, tint = colors.dangerText, modifier = Modifier.padding(top = 2.dp))
                PixelText(errorText, style = PixelTheme.type.small, color = colors.dangerText)
            }
        }
    }
}
