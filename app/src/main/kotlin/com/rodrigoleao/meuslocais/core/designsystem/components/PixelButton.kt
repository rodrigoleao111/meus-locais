package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.Sprite
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

enum class PixelButtonStyle {
    /** Ação principal de formulário (verde). */
    Primary,

    /** Destaque máximo, como "Abrir no Google Maps" (amarelo). */
    Accent,

    /** Ação destrutiva (vermelho). */
    Danger,

    /** Ação secundária, com o visual de painel. */
    Neutral,
}

@Composable
fun PixelButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PixelButtonStyle = PixelButtonStyle.Primary,
    glyph: Sprite? = null,
    enabled: Boolean = true,
) {
    val colors = PixelTheme.colors
    val (fill, content) = when (style) {
        PixelButtonStyle.Primary -> colors.primary to colors.onPrimary
        PixelButtonStyle.Accent -> colors.accent to colors.onAccent
        PixelButtonStyle.Danger -> colors.danger to colors.onDanger
        PixelButtonStyle.Neutral -> colors.panel to colors.textPrimary
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    PixelSurface(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        fill = fill,
        border = colors.panelBorder,
        shadow = colors.panelShadow,
        pressed = pressed && enabled,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.defaultMinSize(minHeight = 24.dp).align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (glyph != null) {
                PixelSprite(glyph, width = 18.dp, tint = content)
                Spacer(Modifier.width(10.dp))
            }
            PixelText(
                text = label.uppercase(),
                style = PixelTheme.type.button,
                color = content,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Botão de ação flutuante: o atalho da ação principal da tela, fixo no canto e por cima do conteúdo.
 * Quem usa decide a posição (normalmente `Modifier.align(Alignment.BottomEnd)` dentro de um Box).
 */
@Composable
fun PixelFab(
    glyph: Sprite,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PixelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    PixelSurface(
        modifier = modifier
            .size(FabSize)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        fill = colors.accent,
        border = colors.panelBorder,
        shadow = colors.panelShadow,
        pressed = pressed,
    ) {
        PixelSprite(glyph, width = 28.dp, tint = colors.onAccent, modifier = Modifier.align(Alignment.Center), contentDescription = contentDescription)
    }
}

private val FabSize = 64.dp

/** Botão quadrado só com um glifo (voltar, configurações, excluir...). Alvo de toque de 48dp. */
@Composable
fun PixelIconButton(
    glyph: Sprite,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = PixelTheme.colors.textPrimary,
    fill: Color = PixelTheme.colors.panel,
    enabled: Boolean = true,
) {
    val colors = PixelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    PixelSurface(
        modifier = modifier
            .size(52.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        fill = fill,
        border = colors.panelBorder,
        shadow = colors.panelShadow,
        shadowOffset = 3.dp,
        pressed = pressed && enabled,
    ) {
        PixelSprite(glyph, width = 18.dp, tint = tint, modifier = Modifier.align(Alignment.Center), contentDescription = contentDescription)
    }
}
