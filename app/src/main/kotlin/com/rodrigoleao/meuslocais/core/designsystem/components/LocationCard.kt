package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.domain.model.GridColumns

/**
 * O atalho de um destino na grade: o próprio quadrado claro do ícone, com a estrela e o "i" junto ao ícone,
 * o ícone no centro e o nome embaixo. Tocar no card abre a rota.
 *
 * - [onClick] nulo deixa o card só para exibição (prévia do formulário).
 * - A estrela alterna favorito; o "i" abre os detalhes.
 * - Favoritos ganham borda amarela e estrela cheia (o amarelo sozinho some no creme).
 * - O fundo é creme nos dois temas, então o conteúdo usa a tinta escura da moldura, não as cores de texto do tema.
 * - O card se ajusta à largura que recebe (ver [CardLook]): com 2 colunas ele é o desenho completo, com 3 e 4
 *   encolhe o ícone, o nome e os glifos, e a estrela e o "i" passam para uma fileira própria acima do ícone.
 */
@Composable
fun LocationCard(
    name: String,
    iconId: String,
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onDetails: (() -> Unit)? = null,
) {
    val colors = PixelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val icon = remember(iconId) { IconCatalog.optionFor(iconId) }

    val clickable = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClickLabel = stringResource(R.string.card_open_route, name),
            onClick = onClick,
        )
    } else {
        Modifier
    }

    val ink = colors.slotBorder
    // Os botões ficam mais suaves que o nome e o ícone: só o favorito marcado pesa um pouco mais.
    val quiet = ink.copy(alpha = 0.55f)
    val strong = ink.copy(alpha = 0.85f)

    BoxWithConstraints(modifier) {
        val look = remember(maxWidth) { CardLook.forWidth(maxWidth) }
        val nameBoxHeight = with(LocalDensity.current) { (look.nameLineHeight * look.nameLines).toDp() }
        val hasActions = onToggleFavorite != null || onDetails != null || isFavorite

        PixelSurface(
            modifier = clickable,
            fill = colors.slot,
            border = if (isFavorite) colors.accent else colors.slotBorder,
            shadow = colors.panelShadow,
            pressed = pressed,
        ) {
            Column(Modifier.fillMaxWidth().padding(look.padding), horizontalAlignment = Alignment.CenterHorizontally) {
                if (look.actionRow == null) {
                    // Desenho completo: os botões ficam nos cantos de cima, ao lado do ícone.
                    Box(Modifier.fillMaxWidth().height(RoomyIconBox)) {
                        PixelSprite(icon.sprite, width = look.icon, modifier = Modifier.align(Alignment.Center))
                        val corner = Modifier.size(CornerTarget)
                        FavoriteSlot(
                            isFavorite, onToggleFavorite, look.glyph, quiet, strong,
                            modifier = corner.align(Alignment.TopStart),
                            contentAlignment = Alignment.Center,
                        )
                        DetailsSlot(
                            name, onDetails, look.glyph, quiet,
                            modifier = corner.align(Alignment.TopEnd),
                            contentAlignment = Alignment.Center,
                        )
                    }
                } else {
                    // Card estreito: os botões ganham uma fileira só deles (metade da largura cada) e o ícone vem depois.
                    if (hasActions) {
                        Box(Modifier.fillMaxWidth().height(look.actionRow)) {
                            val half = Modifier.fillMaxWidth(0.5f).fillMaxHeight()
                            FavoriteSlot(
                                isFavorite, onToggleFavorite, look.glyph, quiet, strong,
                                modifier = half.align(Alignment.CenterStart),
                                contentAlignment = Alignment.CenterStart,
                                inset = look.glyphInset,
                            )
                            DetailsSlot(
                                name, onDetails, look.glyph, quiet,
                                modifier = half.align(Alignment.CenterEnd),
                                contentAlignment = Alignment.CenterEnd,
                                inset = look.glyphInset,
                            )
                        }
                    }
                    PixelSprite(icon.sprite, width = look.icon)
                }

                // O nome reserva sempre o máximo de linhas do tamanho do card (na altura do texto, que acompanha a
                // fonte), então os cards de nome curto e longo ficam do mesmo tamanho. Centralizado: com menos
                // linhas sobra o mesmo espaço em cima e embaixo.
                Box(
                    Modifier.fillMaxWidth().padding(top = look.nameGap).heightIn(min = nameBoxHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    PixelText(
                        text = name,
                        style = PixelTheme.type.bodyStrong.copy(fontSize = look.nameSize, lineHeight = look.nameLineHeight),
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = look.nameLines,
                    )
                }
            }
        }
    }
}

/** Espaço entre os cards da grade: encolhe com as colunas para o card não perder largura à toa. */
val GridColumns.cardSpacing: Dp
    get() = when (this) {
        GridColumns.TWO -> 14.dp
        GridColumns.THREE -> 10.dp
        GridColumns.FOUR -> 8.dp
    }

/**
 * As medidas do card para a largura que ele recebeu. O que decide é a largura real, não o número de colunas:
 * 3 colunas num celular de 320dp tem card mais estreito que 3 num de 412dp.
 *
 * Os tamanhos do ícone (16 pixels) e dos glifos (9 pixels) caem em escala inteira nas densidades comuns,
 * para os pixels não virarem borrão.
 *
 * @param actionRow altura da fileira de botões acima do ícone; `null` quando os botões ficam nos cantos dele.
 * @param glyphInset folga do glifo até a borda do card, na fileira de botões.
 */
private enum class CardLook(
    val padding: Dp,
    val icon: Dp,
    val glyph: Dp,
    val nameSize: TextUnit,
    val nameLineHeight: TextUnit,
    val nameLines: Int,
    val nameGap: Dp,
    val actionRow: Dp?,
    val glyphInset: Dp,
) {
    /** 2 colunas num celular: o desenho completo. A fonte é monoespaçada: 12sp dá ~13 letras por linha. */
    Roomy(8.dp, 76.dp, 20.dp, 12.sp, 18.sp, 2, 0.dp, null, 0.dp),

    /** 3 colunas num celular (card de ~110dp): 8sp dá ~12 letras por linha, em até três linhas. */
    Compact(6.dp, 59.dp, 17.dp, 8.sp, 12.sp, 3, 2.dp, 36.dp, 4.dp),

    /** 4 colunas num celular (card de ~85dp): 6sp dá ~11 letras por linha, em até três linhas. */
    Tiny(4.dp, 47.dp, 14.dp, 6.sp, 9.sp, 3, 2.dp, 32.dp, 4.dp),
    ;

    companion object {
        fun forWidth(width: Dp): CardLook = when {
            width >= 140.dp -> Roomy
            width >= 100.dp -> Compact
            else -> Tiny
        }
    }
}

/** Altura da faixa do ícone no desenho completo; a estrela e o "i" ficam nos cantos de cima dela. */
private val RoomyIconBox = 88.dp

/** Alvo de toque dos botões nos cantos do desenho completo. */
private val CornerTarget = 44.dp

/** Estrela de favorito: botão se houver [onToggle]; sem ele, só uma marca (e só quando é favorito). */
@Composable
private fun FavoriteSlot(
    isFavorite: Boolean,
    onToggle: (() -> Unit)?,
    glyph: Dp,
    quiet: Color,
    strong: Color,
    modifier: Modifier,
    contentAlignment: Alignment,
    inset: Dp = 0.dp,
) {
    if (onToggle == null && !isFavorite) return
    SlotBox(
        label = stringResource(if (isFavorite) R.string.action_unfavorite else R.string.action_favorite),
        onClick = onToggle,
        modifier = modifier,
        contentAlignment = contentAlignment,
    ) {
        PixelSprite(
            sprite = if (isFavorite) GlyphArt.STAR else GlyphArt.STAR_OUTLINE,
            width = glyph,
            tint = if (isFavorite) strong else quiet,
            modifier = Modifier.padding(horizontal = inset),
        )
    }
}

@Composable
private fun DetailsSlot(
    name: String,
    onDetails: (() -> Unit)?,
    glyph: Dp,
    quiet: Color,
    modifier: Modifier,
    contentAlignment: Alignment,
    inset: Dp = 0.dp,
) {
    if (onDetails == null) return
    SlotBox(
        label = stringResource(R.string.card_details, name),
        onClick = onDetails,
        modifier = modifier,
        contentAlignment = contentAlignment,
    ) {
        PixelSprite(GlyphArt.INFO, width = glyph, tint = quiet, modifier = Modifier.padding(horizontal = inset))
    }
}

/** Área de um botão do card; sem [onClick] ela só posiciona o glifo (a marca de favorito da prévia). */
@Composable
private fun SlotBox(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    contentAlignment: Alignment,
    content: @Composable () -> Unit,
) {
    val clickable = if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = label, onClick = onClick) else Modifier
    Box(modifier.then(clickable), contentAlignment = contentAlignment) { content() }
}
