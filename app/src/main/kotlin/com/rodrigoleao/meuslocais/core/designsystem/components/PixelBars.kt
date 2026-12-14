package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.Sprite
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

/** Cabeçalho de tela: botão voltar (opcional), título em fonte pixel e ações à direita. */
@Composable
fun PixelTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = PixelTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            PixelIconButton(GlyphArt.BACK, stringResource(R.string.action_back), onBack)
        }
        PixelText(
            text = title.uppercase(),
            modifier = Modifier.weight(1f),
            style = PixelTheme.type.title,
            color = colors.title,
            maxLines = 2,
        )
        actions()
    }
}

/** Uma aba da barra de navegação inferior. */
class BottomBarItem(val route: String, @StringRes val label: Int, val glyph: Sprite)

/** Barra de navegação inferior: o "console" petróleo com a aba ativa destacada em amarelo. */
@Composable
fun PixelBottomBar(
    items: List<BottomBarItem>,
    selectedRoute: String?,
    onSelect: (BottomBarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PixelTheme.colors
    Column(modifier.fillMaxWidth().background(colors.bar)) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(colors.onBar.copy(alpha = 0.9f)))
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup(),
        ) {
            items.forEach { item ->
                val selected = item.route == selectedRoute
                val tint = if (selected) colors.accent else colors.onBar.copy(alpha = 0.75f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(item) })
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Marcador de aba ativa: um bloco amarelo na borda de cima.
                    Box(Modifier.fillMaxWidth().height(4.dp).background(if (selected) colors.accent else colors.bar))
                    Box(Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                        PixelSprite(item.glyph, width = 22.dp, tint = tint)
                    }
                    PixelText(
                        text = stringResource(item.label),
                        style = PixelTheme.type.smallStrong,
                        color = tint,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
