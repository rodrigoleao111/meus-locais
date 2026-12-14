package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.Sprite

/**
 * Desenha um [Sprite] ampliado por um fator INTEIRO de pixels de tela, sem suavização, para que
 * todo "pixel" do desenho tenha exatamente o mesmo tamanho. O tamanho pedido é o limite: o desenho
 * ocupa o maior múltiplo inteiro que cabe nele.
 *
 * @param width largura máxima; a altura acompanha a proporção do sprite.
 * @param tint se informado, pinta todo o sprite com esta cor (usado nos glifos de interface).
 */
@Composable
fun PixelSprite(
    sprite: Sprite,
    width: Dp,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    contentDescription: String? = null,
) {
    val density = LocalDensity.current
    val scale = remember(width, density.density, sprite) {
        with(density) { (width.toPx() / sprite.width).toInt().coerceAtLeast(1) }
    }
    val widthDp = with(density) { (sprite.width * scale).toDp() }
    val heightDp = with(density) { (sprite.height * scale).toDp() }
    val colorFilter = remember(tint) { tint?.let { ColorFilter.tint(it) } }

    val semantics = if (contentDescription == null) Modifier.clearAndSetSemantics { } else Modifier
    Image(
        bitmap = sprite.bitmap,
        contentDescription = contentDescription,
        modifier = modifier.size(widthDp, heightDp).then(semantics),
        filterQuality = FilterQuality.None,
        colorFilter = colorFilter,
    )
}
