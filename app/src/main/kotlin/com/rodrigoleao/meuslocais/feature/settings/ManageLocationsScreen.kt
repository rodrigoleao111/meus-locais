package com.rodrigoleao.meuslocais.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelDialog
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelIconButton
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelPanel
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSlot
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSprite
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTopBar
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.feature.common.LocationUi

@Composable
fun ManageLocationsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManageLocationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ManageLocationsContent(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = viewModel::onDelete,
        modifier = modifier,
    )
}

@Composable
fun ManageLocationsContent(
    state: ManageUiState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<LocationUi?>(null) }

    Column(modifier.fillMaxSize()) {
        PixelTopBar(title = stringResource(R.string.manage_title), onBack = onBack)

        when {
            state.isLoading -> Unit

            state.locations.isEmpty() -> PixelText(
                stringResource(R.string.manage_empty),
                color = PixelTheme.colors.textSecondary,
                modifier = Modifier.padding(16.dp),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.locations, key = { it.id }) { location ->
                    ManageRow(
                        location = location,
                        onEdit = { onEdit(location.id) },
                        onDelete = { pendingDelete = location },
                    )
                }
                item { Column(Modifier.navigationBarsPadding()) {} }
            }
        }
    }

    pendingDelete?.let { location ->
        PixelDialog(
            title = stringResource(R.string.details_delete_title),
            message = stringResource(R.string.details_delete_message),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            danger = true,
            onConfirm = {
                pendingDelete = null
                onDelete(location.id)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun ManageRow(location: LocationUi, onEdit: () -> Unit, onDelete: () -> Unit) {
    val colors = PixelTheme.colors
    val icon = IconCatalog.optionFor(location.iconId)
    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (location.isFavorite) colors.accent else null,
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelSlot(Modifier.width(56.dp), contentPadding = PaddingValues(4.dp)) {
                PixelSprite(icon.sprite, width = 48.dp, modifier = Modifier.align(Alignment.Center))
            }
            PixelText(location.name, style = PixelTheme.type.bodyStrong, maxLines = 2, modifier = Modifier.weight(1f))
            PixelIconButton(GlyphArt.PENCIL, stringResource(R.string.action_edit), onEdit)
            PixelIconButton(
                GlyphArt.TRASH,
                stringResource(R.string.action_delete),
                onDelete,
                tint = colors.onDanger,
                fill = colors.danger,
            )
        }
    }
}
