package com.rodrigoleao.meuslocais.feature.form

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.LocationCard
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelButton
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelButtonStyle
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelPanel
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSlot
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSprite
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSurface
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTextField
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelToastHost
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTopBar
import com.rodrigoleao.meuslocais.core.designsystem.components.ToastKind
import com.rodrigoleao.meuslocais.core.designsystem.components.rememberPixelToastState
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.core.util.readClipboardText
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.usecase.NameError
import com.rodrigoleao.meuslocais.feature.common.glyph
import com.rodrigoleao.meuslocais.feature.common.labelRes

/**
 * @param pickedIcon ícone escolhido na tela de ícones (resultado da navegação), ou `null`;
 * é aplicado ao formulário e [onPickedIconConsumed] limpa o resultado.
 */
@Composable
fun LocationFormScreen(
    pickedIcon: String?,
    onPickedIconConsumed: () -> Unit,
    onBack: () -> Unit,
    onPickIcon: (currentIconId: String) -> Unit,
    onSaved: (wasEditing: Boolean) -> Unit,
    onNotFound: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocationFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val name by viewModel.name.collectAsStateWithLifecycle()
    val link by viewModel.link.collectAsStateWithLifecycle()
    val iconId by viewModel.iconId.collectAsStateWithLifecycle()
    val travelModeId by viewModel.travelModeId.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberPixelToastState()

    val clipboardEmpty = stringResource(R.string.form_clipboard_empty)
    val clipboardNoLink = stringResource(R.string.form_clipboard_no_link)
    val sharedNoLink = stringResource(R.string.form_shared_no_link)
    val saveFailed = stringResource(R.string.error_save_failed)
    val notFound = stringResource(R.string.details_not_found)

    LaunchedEffect(pickedIcon) {
        if (pickedIcon != null) {
            viewModel.onIconChange(pickedIcon)
            onPickedIconConsumed()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is FormEvent.Saved -> onSaved(event.wasEditing)
                FormEvent.NotFound -> {
                    toast.show(notFound, ToastKind.Error)
                    onNotFound()
                }
                FormEvent.SaveFailed -> toast.show(saveFailed, ToastKind.Error)
                FormEvent.ClipboardEmpty -> toast.show(clipboardEmpty)
                FormEvent.ClipboardHasNoLink -> toast.show(clipboardNoLink, ToastKind.Error)
                FormEvent.SharedHasNoLink -> toast.show(sharedNoLink, ToastKind.Error)
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        LocationFormContent(
            state = state,
            name = name,
            link = link,
            iconId = iconId,
            travelMode = TravelMode.fromId(travelModeId),
            onNameChange = viewModel::onNameChange,
            onLinkChange = viewModel::onLinkChange,
            onPaste = { viewModel.onPaste(context.readClipboardText()) },
            onPickIcon = { onPickIcon(iconId) },
            onTravelModeChange = viewModel::onTravelModeChange,
            onSave = viewModel::onSave,
            onBack = onBack,
        )
        PixelToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
}

/** Formulário sem ViewModel: recebe tudo pronto e só devolve eventos. */
@Composable
fun LocationFormContent(
    state: FormUiState,
    name: String,
    link: String,
    iconId: String,
    travelMode: TravelMode,
    onNameChange: (String) -> Unit,
    onLinkChange: (String) -> Unit,
    onPaste: () -> Unit,
    onPickIcon: () -> Unit,
    onTravelModeChange: (TravelMode) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PixelTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier.fillMaxSize().imePadding()) {
        PixelTopBar(
            title = stringResource(if (state.isEditing) R.string.edit_title else R.string.add_title),
            onBack = onBack,
        )

        if (state.isLoading) return@Column

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Link do Google Maps
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PixelTextField(
                    value = link,
                    onValueChange = onLinkChange,
                    label = stringResource(R.string.form_link_label),
                    placeholder = stringResource(R.string.form_link_hint),
                    errorText = state.linkError?.let { stringResource(it.messageRes()) },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri),
                )
                PixelButton(
                    label = stringResource(R.string.form_paste),
                    onClick = onPaste,
                    modifier = Modifier.fillMaxWidth(),
                    style = PixelButtonStyle.Neutral,
                    glyph = GlyphArt.CLIPBOARD,
                )
                if (state.linkRecognized && state.linkError == null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PixelSprite(GlyphArt.CHECK, width = 14.dp, tint = colors.primary)
                        PixelText(
                            stringResource(R.string.form_link_recognized),
                            style = PixelTheme.type.smallStrong,
                            color = colors.primary,
                        )
                    }
                } else if (state.linkError == null) {
                    PixelText(
                        stringResource(R.string.form_link_help),
                        style = PixelTheme.type.small,
                        color = colors.textSecondary,
                    )
                }
            }

            // Nome
            PixelTextField(
                value = name,
                onValueChange = onNameChange,
                label = stringResource(R.string.form_name_label),
                placeholder = stringResource(R.string.form_name_hint),
                errorText = state.nameError?.let { stringResource(it.messageRes(), Location.NAME_MAX_LENGTH) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
                trailing = {
                    PixelText(
                        stringResource(R.string.form_name_counter, name.length, Location.NAME_MAX_LENGTH),
                        style = PixelTheme.type.small,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                },
            )

            // Ícone
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelText(stringResource(R.string.form_icon_label).uppercase(), style = PixelTheme.type.heading, color = colors.title)
                IconRow(iconId = iconId, onClick = onPickIcon)
            }

            // Como ir
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelText(stringResource(R.string.form_travel_label).uppercase(), style = PixelTheme.type.heading, color = colors.title)
                TravelModeSelector(selected = travelMode, onSelect = onTravelModeChange)
                PixelText(stringResource(R.string.form_travel_hint), style = PixelTheme.type.small, color = colors.textSecondary)
            }

            // Prévia
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PixelText(stringResource(R.string.form_preview_label).uppercase(), style = PixelTheme.type.heading, color = colors.title)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LocationCard(
                        name = name.trim().ifEmpty { stringResource(R.string.form_preview_name_fallback) },
                        iconId = iconId,
                        isFavorite = false,
                        modifier = Modifier.width(168.dp),
                    )
                }
            }
        }

        PixelButton(
            label = stringResource(if (state.isSaving) R.string.form_saving else R.string.form_save),
            onClick = onSave,
            enabled = !state.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp)
                .navigationBarsPadding(),
        )
    }
}

/** Linha que mostra o ícone escolhido e abre a tela de seleção. */
@Composable
private fun IconRow(iconId: String, onClick: () -> Unit) {
    val colors = PixelTheme.colors
    val option = IconCatalog.optionFor(iconId)
    PixelPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            PixelSlot(Modifier.width(72.dp), contentPadding = PaddingValues(4.dp)) {
                PixelSprite(option.sprite, width = 56.dp, modifier = Modifier.align(Alignment.Center))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PixelText(stringResource(option.label), style = PixelTheme.type.bodyStrong)
                PixelText(stringResource(R.string.form_icon_hint), style = PixelTheme.type.small, color = colors.textSecondary)
            }
            PixelSprite(GlyphArt.CHEVRON, width = 18.dp, tint = colors.textSecondary)
        }
    }
}

/** Os quatro modos em grade 2x2: um grupo de opções exclusivas, em que a escolhida fica verde. */
@Composable
private fun TravelModeSelector(selected: TravelMode, onSelect: (TravelMode) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TravelMode.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { mode ->
                    TravelModeOption(mode, selected = mode == selected, onClick = { onSelect(mode) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun TravelModeOption(mode: TravelMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PixelTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val content = if (selected) colors.onPrimary else colors.textPrimary

    PixelSurface(
        modifier = modifier.selectable(
            selected = selected,
            interactionSource = interaction,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
        fill = if (selected) colors.primary else colors.panel,
        border = colors.panelBorder,
        shadow = colors.panelShadow,
        shadowOffset = 3.dp,
        pressed = pressed,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PixelSprite(mode.glyph(), width = 27.dp, tint = content)
            PixelText(stringResource(mode.labelRes()), style = PixelTheme.type.small, color = content, maxLines = 2, modifier = Modifier.weight(1f))
        }
    }
}

@StringRes
private fun MapsLinkError.messageRes(): Int = when (this) {
    MapsLinkError.EMPTY -> R.string.error_link_empty
    MapsLinkError.NOT_MAPS_LINK -> R.string.error_link_not_maps
    MapsLinkError.DESTINATION_NOT_FOUND -> R.string.error_link_destination
    MapsLinkError.SHORT_LINK_UNRESOLVED -> R.string.error_link_short
}

@StringRes
private fun NameError.messageRes(): Int = when (this) {
    NameError.EMPTY -> R.string.error_name_empty
    NameError.TOO_LONG -> R.string.error_name_too_long
}
