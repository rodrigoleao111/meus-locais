package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

/** Texto do design system: o estilo vem de [PixelTheme.type] e a cor padrão é a do tema. */
@Composable
fun PixelText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = PixelTheme.type.body,
    color: Color = PixelTheme.colors.textPrimary,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = textAlign ?: TextAlign.Unspecified),
        maxLines = maxLines,
        overflow = overflow,
    )
}
