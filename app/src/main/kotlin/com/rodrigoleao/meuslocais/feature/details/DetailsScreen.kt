package com.rodrigoleao.meuslocais.feature.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelButton
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelButtonStyle
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelDialog
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelIconButton
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelPanel
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSlot
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSprite
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelToastHost
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTopBar
import com.rodrigoleao.meuslocais.core.designsystem.components.ToastKind
import com.rodrigoleao.meuslocais.core.designsystem.components.rememberPixelToastState
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.core.shortcuts.LauncherShortcuts
import com.rodrigoleao.meuslocais.feature.common.glyph
import com.rodrigoleao.meuslocais.feature.common.labelRes
import com.rodrigoleao.meuslocais.feature.common.rememberRouteOpener
import java.text.DateFormat
import java.util.Date

/**
 * @param updated `true` logo depois de voltar da edição com o local salvo (resultado da tela de edição);
 * mostra o aviso e chama [onUpdatedShown] para o sinal ser consumido.
 */
@Composable
fun DetailsScreen(
    updated: Boolean,
    onUpdatedShown: () -> Unit,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = rememberPixelToastState()
    val openRoute = rememberRouteOpener(toast)
    val context = LocalContext.current
    val canPinShortcut = remember(context) { LauncherShortcuts.canPin(context) }
    val updatedText = stringResource(R.string.form_updated)
    val pinRequestedText = stringResource(R.string.shortcut_pin_requested)
    val pinAlreadyText = stringResource(R.string.shortcut_pin_already)
    val pinFailedText = stringResource(R.string.shortcut_pin_failed)

    // Excluído (aqui ou por outro caminho): não há mais o que mostrar.
    LaunchedEffect(state) {
        if (state is DetailsState.NotFound) onBack()
    }
    LaunchedEffect(updated) {
        if (updated) {
            toast.show(updatedText, ToastKind.Reward)
            onUpdatedShown()
        }
    }

    Box(modifier.fillMaxSize()) {
        when (val current = state) {
            is DetailsState.Content -> DetailsContent(
                location = current.location,
                onBack = onBack,
                onOpenRoute = { openRoute(current.location.routeUrl) },
                canPinShortcut = canPinShortcut,
                onPinShortcut = {
                    val place = current.location
                    when {
                        LauncherShortcuts.isPinned(context, place.id) -> toast.show(pinAlreadyText, ToastKind.Info)
                        LauncherShortcuts.requestPin(context, place.id, place.name, place.iconId) ->
                            toast.show(pinRequestedText, ToastKind.Info)
                        else -> toast.show(pinFailedText, ToastKind.Error)
                    }
                },
                onToggleFavorite = viewModel::onToggleFavorite,
                onEdit = { onEdit(current.location.id) },
                onDelete = viewModel::onDelete,
            )

            DetailsState.Loading, DetailsState.NotFound -> PixelTopBar(
                title = stringResource(R.string.details_title),
                onBack = onBack,
            )
        }
        PixelToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
}

/** Detalhes sem ViewModel: o diálogo de exclusão é o único estado local. */
@Composable
fun DetailsContent(
    location: DetailsUi,
    onBack: () -> Unit,
    onOpenRoute: () -> Unit,
    canPinShortcut: Boolean,
    onPinShortcut: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PixelTheme.colors
    var confirmingDelete by remember { mutableStateOf(false) }
    val option = IconCatalog.optionFor(location.iconId)
    val savedOn = remember(location.createdAt) { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(location.createdAt)) }

    Column(modifier.fillMaxSize()) {
        PixelTopBar(
            title = stringResource(R.string.details_title),
            onBack = onBack,
            actions = {
                PixelIconButton(
                    glyph = if (location.isFavorite) GlyphArt.STAR else GlyphArt.STAR_OUTLINE,
                    contentDescription = stringResource(if (location.isFavorite) R.string.action_unfavorite else R.string.action_favorite),
                    onClick = onToggleFavorite,
                    tint = if (location.isFavorite) colors.accent else colors.textPrimary,
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (location.isFavorite) colors.accent else null,
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PixelSlot(Modifier.size(128.dp), contentPadding = PaddingValues(8.dp)) {
                        PixelSprite(option.sprite, width = 96.dp, modifier = Modifier.align(Alignment.Center))
                    }
                    PixelText(
                        text = location.name,
                        style = PixelTheme.type.heading,
                        color = colors.title,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PixelText(
                        text = stringResource(option.label),
                        style = PixelTheme.type.small,
                        color = colors.textSecondary,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelText(
                    stringResource(R.string.details_destination_label).uppercase(),
                    style = PixelTheme.type.heading,
                    color = colors.title,
                )
                PixelText(
                    text = location.destination ?: stringResource(R.string.maps_invalid_destination),
                    style = PixelTheme.type.body,
                    color = if (location.destination == null) colors.dangerText else colors.textPrimary,
                )
                PixelText(
                    stringResource(R.string.details_created, savedOn),
                    style = PixelTheme.type.small,
                    color = colors.textSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelText(
                    stringResource(R.string.details_travel_label).uppercase(),
                    style = PixelTheme.type.heading,
                    color = colors.title,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PixelSprite(location.travelMode.glyph(), width = 27.dp, tint = colors.textPrimary)
                    PixelText(
                        text = stringResource(location.travelMode.labelRes()),
                        style = PixelTheme.type.body,
                        color = colors.textPrimary,
                    )
                }
            }

            PixelButton(
                label = stringResource(R.string.details_open_maps),
                onClick = onOpenRoute,
                modifier = Modifier.fillMaxWidth(),
                style = PixelButtonStyle.Accent,
                glyph = GlyphArt.ARROW_RIGHT,
            )

            if (canPinShortcut) {
                PixelButton(
                    label = stringResource(R.string.details_pin_shortcut),
                    onClick = onPinShortcut,
                    modifier = Modifier.fillMaxWidth(),
                    style = PixelButtonStyle.Neutral,
                    glyph = GlyphArt.PIN,
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PixelButton(
                    label = stringResource(R.string.action_edit),
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    style = PixelButtonStyle.Neutral,
                    glyph = GlyphArt.PENCIL,
                )
                PixelButton(
                    label = stringResource(R.string.action_delete),
                    onClick = { confirmingDelete = true },
                    modifier = Modifier.weight(1f),
                    style = PixelButtonStyle.Danger,
                    glyph = GlyphArt.TRASH,
                )
            }
            Box(Modifier.navigationBarsPadding())
        }
    }

    if (confirmingDelete) {
        PixelDialog(
            title = stringResource(R.string.details_delete_title),
            message = stringResource(R.string.details_delete_message),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            danger = true,
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )
    }
}
