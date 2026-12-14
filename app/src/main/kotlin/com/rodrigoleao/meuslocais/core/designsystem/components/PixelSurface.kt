package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

/**
 * Base de todas as caixas do app, inspirada nas janelas de diálogo de RPG: cantos chanfrados de um
 * "pixel", borda grossa e uma sombra em bloco (sem desfoque) atrás.
 *
 * Todas as medidas são arredondadas para pixels inteiros de tela, para as bordas ficarem nítidas.
 * Quando [pressed], a caixa "afunda" sobre a própria sombra, como um botão físico.
 */
@Composable
fun PixelSurface(
    modifier: Modifier = Modifier,
    fill: Color,
    border: Color,
    shadow: Color? = null,
    borderWidth: Dp = 3.dp,
    shadowOffset: Dp = 4.dp,
    pressed: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val borderPx = with(density) { borderWidth.roundToPx().coerceAtLeast(1) }
    val shadowPx = if (shadow == null) 0 else with(density) { shadowOffset.roundToPx() }
    val shadowDp = with(density) { shadowPx.toDp() }
    val borderDp = with(density) { borderPx.toDp() }

    // O Box externo reserva o espaço da sombra; propagateMinConstraints faz o conteúdo preencher o espaço pedido.
    Box(modifier.padding(end = shadowDp, bottom = shadowDp), propagateMinConstraints = true) {
        if (shadow != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset { IntOffset(shadowPx, shadowPx) }
                    .drawBehind { drawPixelRect(shadow, 0f, 0f, size.width, size.height, borderPx.toFloat()) },
            )
        }
        Box(
            Modifier
                .offset { if (pressed) IntOffset(shadowPx, shadowPx) else IntOffset.Zero }
                .drawBehind {
                    val n = borderPx.toFloat()
                    drawPixelRect(border, 0f, 0f, size.width, size.height, n)
                    drawPixelRect(fill, n, n, size.width - n, size.height - n, n)
                }
                .padding(borderDp)
                .padding(contentPadding),
            content = content,
        )
    }
}

/** Retângulo com os cantos cortados por [notch] pixels: duas faixas em cruz. */
private fun DrawScope.drawPixelRect(color: Color, left: Float, top: Float, right: Float, bottom: Float, notch: Float) {
    val width = right - left
    val height = bottom - top
    if (width <= 2 * notch || height <= 2 * notch) {
        drawRect(color, Offset(left, top), Size(width, height))
        return
    }
    drawRect(color, Offset(left + notch, top), Size(width - 2 * notch, height))
    drawRect(color, Offset(left, top + notch), Size(width, height - 2 * notch))
}

/** Caixa de conteúdo padrão (cards, painéis, diálogos). */
@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    pressed: Boolean = false,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = PixelTheme.colors
    PixelSurface(
        modifier = modifier,
        fill = colors.panel,
        border = borderColor ?: colors.panelBorder,
        shadow = colors.panelShadow,
        pressed = pressed,
        contentPadding = contentPadding,
        content = content,
    )
}

/** Moldura rebaixada onde os sprites são exibidos: fundo creme nos dois temas, para as cores da arte aparecerem iguais. */
@Composable
fun PixelSlot(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = PixelTheme.colors
    PixelSurface(
        modifier = modifier,
        fill = colors.slot,
        border = if (selected) colors.accent else colors.slotBorder,
        borderWidth = if (selected) 4.dp else 3.dp,
        contentPadding = contentPadding,
        content = content,
    )
}
