package com.rodrigoleao.meuslocais.feature

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.SemanticsMatcher
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.button
import com.rodrigoleao.meuslocais.core.designsystem.theme.MeusLocaisTheme
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.usecase.NameError
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.common.labelRes
import com.rodrigoleao.meuslocais.feature.details.DetailsContent
import com.rodrigoleao.meuslocais.feature.details.DetailsUi
import com.rodrigoleao.meuslocais.feature.form.FormUiState
import com.rodrigoleao.meuslocais.feature.form.LocationFormContent
import com.rodrigoleao.meuslocais.feature.settings.ManageLocationsContent
import com.rodrigoleao.meuslocais.feature.settings.ManageUiState
import com.rodrigoleao.meuslocais.feature.settings.SettingsContent
import com.rodrigoleao.meuslocais.hasClickLabel
import com.rodrigoleao.meuslocais.hasTextInDialog
import com.rodrigoleao.meuslocais.str
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FormDetailsSettingsContentTest {

    @get:Rule
    val compose = createComposeRule()

    // --- Formulário ---

    private fun form(
        state: FormUiState = FormUiState(),
        name: String = "",
        link: String = "",
        onNameChange: (String) -> Unit = {},
        onLinkChange: (String) -> Unit = {},
        onPaste: () -> Unit = {},
        onPickIcon: () -> Unit = {},
        travelMode: TravelMode = TravelMode.DEFAULT,
        onTravelModeChange: (TravelMode) -> Unit = {},
        onSave: () -> Unit = {},
        onBack: () -> Unit = {},
    ) = compose.setContent {
        MeusLocaisTheme(ThemeMode.DAY) {
            LocationFormContent(
                state, name, link, "other", travelMode,
                onNameChange, onLinkChange, onPaste, onPickIcon, onTravelModeChange, onSave, onBack,
            )
        }
    }

    @Test
    fun formularioMostraOsErrosDosDoisCampos() {
        form(FormUiState(nameError = NameError.EMPTY, linkError = MapsLinkError.NOT_MAPS_LINK))

        compose.onNodeWithText(str(R.string.error_name_empty)).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.error_link_not_maps)).assertIsDisplayed()
    }

    @Test
    fun avisaQuandoOLinkJaFoiReconhecido() {
        form(FormUiState(linkRecognized = true))

        compose.onNodeWithText(str(R.string.form_link_recognized)).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.form_link_help)).assertDoesNotExist()
    }

    @Test
    fun digitarNosCamposChamaOsCallbacks() {
        var name by mutableStateOf("")
        var link by mutableStateOf("")
        compose.setContent {
            MeusLocaisTheme(ThemeMode.DAY) {
                LocationFormContent(
                    FormUiState(), name, link, "other", TravelMode.DEFAULT,
                    { name = it }, { link = it }, {}, {}, {}, {}, {},
                )
            }
        }

        compose.onNodeWithText(str(R.string.form_link_hint)).performTextInput("https://maps.app.goo.gl/abc")
        compose.onNodeWithText(str(R.string.form_name_hint)).performTextInput("Casa da vovó")

        assertThat(link).isEqualTo("https://maps.app.goo.gl/abc")
        assertThat(name).isEqualTo("Casa da vovó")
    }

    @Test
    fun previaEspelhaONomeDigitado() {
        form(name = "Academia")
        // Um no campo de texto, outro no cartão da prévia.
        compose.onAllNodesWithText("Academia").assertCountEquals(2)
    }

    @Test
    fun botoesColarSalvarEIconeChamamOsCallbacks() {
        var pasted = 0
        var saved = 0
        var iconRequested = 0
        form(onPaste = { pasted++ }, onSave = { saved++ }, onPickIcon = { iconRequested++ })

        compose.onNodeWithText(button(R.string.form_paste)).performClick()
        compose.onNodeWithText(button(R.string.form_save)).performClick()
        compose.onNodeWithText(str(R.string.form_icon_hint)).performClick()

        assertThat(pasted).isEqualTo(1)
        assertThat(saved).isEqualTo(1)
        assertThat(iconRequested).isEqualTo(1)
    }

    @Test
    fun formularioOferecaOsQuatroModosEMarcaOAtual() {
        // O seletor fica abaixo da dobra em aparelhos baixos: o teste rola até cada opção.
        form(travelMode = TravelMode.WALKING)

        TravelMode.entries.forEach { mode ->
            val option = compose.onNode(hasText(str(mode.labelRes())) and hasClickAction()).performScrollTo()
            if (mode == TravelMode.WALKING) option.assertIsSelected() else option.assertIsNotSelected()
        }
    }

    @Test
    fun escolherUmModoDeTransporteAvisaAEscolha() {
        var chosen: TravelMode? = null
        form(onTravelModeChange = { chosen = it })

        compose.onNode(hasText(str(R.string.travel_transit)) and hasClickAction()).performScrollTo().performClick()

        assertThat(chosen).isEqualTo(TravelMode.TRANSIT)
    }

    @Test
    fun salvandoOBotaoFicaDesabilitadoEMostraVerificando() {
        form(FormUiState(isSaving = true))

        compose.onNodeWithText(button(R.string.form_saving)).assertIsNotEnabled()
        compose.onNodeWithText(button(R.string.form_save)).assertDoesNotExist()
    }

    @Test
    fun editandoOTituloMudaParaEditar() {
        form(FormUiState(isEditing = true))
        compose.onNodeWithText(str(R.string.edit_title).uppercase()).assertIsDisplayed()
    }

    @Test
    fun voltarChamaOnBack() {
        var back = 0
        form(onBack = { back++ })

        compose.onNode(hasClickLabel(str(R.string.action_back))).performClick()

        assertThat(back).isEqualTo(1)
    }

    // --- Detalhes ---

    private val details = DetailsUi(
        id = 5,
        name = "Treino",
        iconId = "gym",
        isFavorite = false,
        destination = "Smart Fit - Av. Paulista",
        routeUrl = "https://www.google.com/maps/dir/?api=1&destination=x",
        createdAt = 1_700_000_000_000,
        travelMode = TravelMode.DEFAULT,
    )

    private fun details(
        location: DetailsUi = details,
        onOpenRoute: () -> Unit = {},
        canPinShortcut: Boolean = false,
        onPinShortcut: () -> Unit = {},
        onToggleFavorite: () -> Unit = {},
        onEdit: () -> Unit = {},
        onDelete: () -> Unit = {},
    ) = compose.setContent {
        MeusLocaisTheme(ThemeMode.NIGHT) {
            DetailsContent(location, onBack = {}, onOpenRoute, canPinShortcut, onPinShortcut, onToggleFavorite, onEdit, onDelete)
        }
    }

    @Test
    fun detalhesMostraNomeDestinoETipo() {
        details()

        compose.onNodeWithText("Treino").assertIsDisplayed()
        compose.onNodeWithText("Smart Fit - Av. Paulista").assertIsDisplayed()
        compose.onNodeWithText(str(R.string.icon_gym)).assertIsDisplayed()
    }

    @Test
    fun detalhesMostraComoIrDeCadaLocal() {
        var shown by mutableStateOf(details)
        compose.setContent {
            MeusLocaisTheme(ThemeMode.NIGHT) {
                DetailsContent(
                    shown, onBack = {}, onOpenRoute = {}, canPinShortcut = false, onPinShortcut = {},
                    onToggleFavorite = {}, onEdit = {}, onDelete = {},
                )
            }
        }
        compose.onNodeWithText(str(R.string.details_travel_label).uppercase()).performScrollTo().assertIsDisplayed()

        TravelMode.entries.forEach { mode ->
            shown = details.copy(travelMode = mode)
            compose.onNodeWithText(str(mode.labelRes())).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun detalhesOfereceFixarNaTelaInicialQuandoOLauncherPermite() {
        var pinned = 0
        details(canPinShortcut = true, onPinShortcut = { pinned++ })

        compose.onNodeWithText(button(R.string.details_pin_shortcut)).performScrollTo().assertIsDisplayed().performClick()

        assertThat(pinned).isEqualTo(1)
    }

    @Test
    fun detalhesEscondeFixarNaTelaInicialQuandoOLauncherNaoPermite() {
        details(canPinShortcut = false)

        compose.onNodeWithText(button(R.string.details_pin_shortcut)).assertDoesNotExist()
    }

    @Test
    fun detalhesSemDestinoAvisaQueOLinkNaoServe() {
        details(details.copy(destination = null, routeUrl = null))

        compose.onNodeWithText(str(R.string.maps_invalid_destination)).assertIsDisplayed()
    }

    @Test
    fun abrirEditarEFavoritarChamamOsCallbacks() {
        var opened = 0
        var edited = 0
        var favorited = 0
        details(onOpenRoute = { opened++ }, onEdit = { edited++ }, onToggleFavorite = { favorited++ })

        compose.onNodeWithText(button(R.string.details_open_maps)).performClick()
        compose.onNodeWithText(button(R.string.action_edit)).performClick()
        compose.onNode(hasClickLabel(str(R.string.action_favorite))).performClick()

        assertThat(listOf(opened, edited, favorited)).containsExactly(1, 1, 1)
    }

    @Test
    fun excluirPedeConfirmacaoComATextoDoBriefing() {
        var deleted = 0
        details(onDelete = { deleted++ })

        compose.onNodeWithText(button(R.string.action_delete)).performClick()

        compose.onNodeWithText("Deseja realmente excluir este local?").assertIsDisplayed()
        assertThat(deleted).isEqualTo(0)
    }

    @Test
    fun cancelarAExclusaoFechaODialogoESemApagar() {
        var deleted = 0
        details(onDelete = { deleted++ })
        compose.onNodeWithText(button(R.string.action_delete)).performClick()

        compose.onNode(hasTextInDialog(button(R.string.action_cancel))).performClick()

        compose.onNodeWithText(str(R.string.details_delete_message)).assertDoesNotExist()
        assertThat(deleted).isEqualTo(0)
    }

    @Test
    fun confirmarAExclusaoChamaOnDelete() {
        var deleted = 0
        details(onDelete = { deleted++ })
        compose.onNodeWithText(button(R.string.action_delete)).performClick()

        compose.onNode(hasTextInDialog(button(R.string.action_delete))).performClick()

        assertThat(deleted).isEqualTo(1)
        compose.onNodeWithText(str(R.string.details_delete_message)).assertDoesNotExist()
    }

    // --- Gerenciar locais ---

    private val manageItems = listOf(
        LocationUi(1, "Casa", "home", false, "u1"),
        LocationUi(2, "Trabalho", "work", true, "u2"),
    )

    @Test
    fun gerenciarExcluiSoDepoisDeConfirmar() {
        var deleted: Long? = null
        compose.setContent {
            MeusLocaisTheme(ThemeMode.DAY) {
                ManageLocationsContent(ManageUiState(manageItems, isLoading = false), onBack = {}, onEdit = {}, onDelete = { deleted = it })
            }
        }

        compose.onAllNodes(hasClickLabel(str(R.string.action_delete)))[1].performClick()
        assertThat(deleted).isNull()
        compose.onNode(hasTextInDialog(button(R.string.action_delete))).performClick()

        assertThat(deleted).isEqualTo(2L)
    }

    @Test
    fun gerenciarEditarPassaOId() {
        var edited: Long? = null
        compose.setContent {
            MeusLocaisTheme(ThemeMode.DAY) {
                ManageLocationsContent(ManageUiState(manageItems, isLoading = false), onBack = {}, onEdit = { edited = it }, onDelete = {})
            }
        }

        compose.onAllNodes(hasClickLabel(str(R.string.action_edit)))[0].performClick()

        assertThat(edited).isEqualTo(1L)
    }

    @Test
    fun gerenciarVazioMostraAMensagem() {
        compose.setContent {
            MeusLocaisTheme(ThemeMode.DAY) {
                ManageLocationsContent(ManageUiState(emptyList(), isLoading = false), onBack = {}, onEdit = {}, onDelete = {})
            }
        }

        compose.onNodeWithText(str(R.string.manage_empty)).assertIsDisplayed()
    }

    // --- Ajustes ---

    private fun settings(
        mode: ThemeMode,
        columns: GridColumns = GridColumns.TWO,
        onThemeSelected: (ThemeMode) -> Unit = {},
        onColumnsSelected: (GridColumns) -> Unit = {},
        onManage: () -> Unit = {},
        onRate: () -> Unit = {},
        onCheckUpdate: () -> Unit = {},
    ) = compose.setContent {
        MeusLocaisTheme(mode) {
            SettingsContent(mode, "1.0.0", onThemeSelected, columns, onColumnsSelected, onManage, onRate, onCheckUpdate)
        }
    }

    private val isSelected = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

    @Test
    fun ajustesMarcaOTemaAtualEMostraAVersao() {
        settings(ThemeMode.NIGHT)

        compose.onNode(isSelected and androidx.compose.ui.test.hasText(button(R.string.settings_theme_night))).assertIsDisplayed()
        // A tela rola: em aparelhos baixos (tablet em paisagem) a versão fica abaixo da dobra.
        compose.onNodeWithText(str(R.string.settings_version, "1.0.0")).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun escolherODiaAvisaOTema() {
        var chosen: ThemeMode? = null
        settings(ThemeMode.NIGHT, onThemeSelected = { chosen = it })

        compose.onNodeWithText(button(R.string.settings_theme_day)).performClick()

        assertThat(chosen).isEqualTo(ThemeMode.DAY)
    }

    /** O botão de uma opção de colunas: o rótulo é só o número, a descrição é "N colunas". */
    private fun columnsButton(count: Int) = androidx.compose.ui.test.hasContentDescription(str(R.string.settings_columns_option, count))

    @Test
    fun ajustesMarcamAsColunasAtuais() {
        settings(ThemeMode.NIGHT, columns = GridColumns.THREE)

        compose.onNode(columnsButton(3) and isSelected).assertIsDisplayed()
        compose.onNode(columnsButton(2) and isSelected.not()).assertIsDisplayed()
        compose.onNode(columnsButton(4) and isSelected.not()).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.settings_columns_hint)).assertIsDisplayed()
    }

    @Test
    fun escolherQuatroColunasAvisaAEscolha() {
        var chosen: GridColumns? = null
        settings(ThemeMode.NIGHT, onColumnsSelected = { chosen = it })

        compose.onNode(columnsButton(4)).performClick()

        assertThat(chosen).isEqualTo(GridColumns.FOUR)
    }

    @Test
    fun escolherAsColunasNaoMudaOTema() {
        var theme: ThemeMode? = null
        settings(ThemeMode.NIGHT, onThemeSelected = { theme = it }, onColumnsSelected = {})

        compose.onNode(columnsButton(3)).performClick()

        assertThat(theme).isNull()
    }

    @Test
    fun linhasChamamGerenciarEAvaliar() {
        var managed = 0
        var rated = 0
        settings(ThemeMode.DAY, onManage = { managed++ }, onRate = { rated++ })

        compose.onNodeWithText(str(R.string.settings_manage)).performScrollTo().performClick()
        compose.onNodeWithText(str(R.string.settings_rate)).performScrollTo().performClick()

        assertThat(managed).isEqualTo(1)
        assertThat(rated).isEqualTo(1)
    }

    @Test
    fun linhaDeAtualizacaoPedeAVerificacao() {
        var checked = 0
        settings(ThemeMode.NIGHT, onCheckUpdate = { checked++ })

        compose.onNodeWithText(str(R.string.settings_update)).performScrollTo().assertIsDisplayed().performClick()

        assertThat(checked).isEqualTo(1)
    }

    @Test
    fun sobreEPrivacidadeAbremDialogosQueFecham() {
        settings(ThemeMode.DAY)

        compose.onNodeWithText(str(R.string.settings_about)).performClick()
        compose.onNodeWithText(str(R.string.about_body)).assertIsDisplayed()
        compose.onNode(hasTextInDialog(button(R.string.action_close))).performClick()
        compose.onNodeWithText(str(R.string.about_body)).assertDoesNotExist()

        compose.onNodeWithText(str(R.string.settings_privacy)).performClick()
        compose.onNodeWithText(str(R.string.privacy_body)).assertIsDisplayed()
    }
}
