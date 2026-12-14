package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconOption
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

private const val COLUMNS = 4

/** Grade de seleção da biblioteca de ícones. Exatamente um fica selecionado, com um selo de check. */
@Composable
fun IconPicker(
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconCatalog.all.chunked(COLUMNS).forEach { rowOptions ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowOptions.forEach { option ->
                    IconCell(
                        option = option,
                        selected = option.id == selectedId,
                        onClick = { onSelect(option.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                // Completa a última linha para as células manterem o mesmo tamanho.
                repeat(COLUMNS - rowOptions.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun IconCell(
    option: IconOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PixelTheme.colors
    val label = stringResource(option.label)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        PixelSlot(
            modifier = Modifier.matchParentSize(),
            selected = selected,
            contentPadding = PaddingValues(4.dp),
        ) {
            PixelSprite(
                sprite = option.sprite,
                width = 48.dp,
                modifier = Modifier.align(Alignment.Center),
                contentDescription = label,
            )
        }
        if (selected) {
            PixelSurface(
                modifier = Modifier.align(Alignment.TopEnd).size(22.dp),
                fill = colors.accent,
                border = colors.slotBorder,
                borderWidth = 2.dp,
            ) {
                PixelSprite(
                    GlyphArt.CHECK,
                    width = 12.dp,
                    tint = colors.onAccent,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}
