package com.rodrigoleao.meuslocais.feature

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.button
import com.rodrigoleao.meuslocais.core.designsystem.theme.MeusLocaisTheme
import com.rodrigoleao.meuslocais.domain.model.AppRelease
import com.rodrigoleao.meuslocais.domain.model.AppVersion
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.feature.settings.UpdateDialog
import com.rodrigoleao.meuslocais.feature.settings.UpdateUiState
import com.rodrigoleao.meuslocais.str
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val release = AppRelease(AppVersion(1, 2, 0), "https://github.com/exemplo/app/releases/download/v1.2.0/app.apk", sizeBytes = 1_567_998)
    private val apk = File("meus-locais-1.2.0.apk")

    private var state by mutableStateOf<UpdateUiState>(UpdateUiState.Idle)
    private var canInstall by mutableStateOf(true)
    private var checked = 0
    private var downloaded = 0
    private var dismissed = 0
    private var installed: File? = null

    /** Um só `setContent`: os testes mudam [state] em vez de recompor. */
    private fun show(initial: UpdateUiState, canInstall: Boolean = true) {
        state = initial
        this.canInstall = canInstall
        compose.setContent {
            MeusLocaisTheme(ThemeMode.DAY) {
                UpdateDialog(
                    state = state,
                    currentVersion = "1.1.0",
                    canInstall = this.canInstall,
                    onCheck = { checked++ },
                    onDownload = { downloaded++ },
                    onInstall = { installed = it },
                    onDismiss = { dismissed++ },
                )
            }
        }
    }

    private fun title() = compose.onNodeWithText(str(R.string.update_title).uppercase())

    @Test
    fun semEtapaEmAndamentoNaoHaDialogo() {
        show(UpdateUiState.Idle)

        title().assertDoesNotExist()
    }

    @Test
    fun procurandoMostraOAvisoEPodeSerCancelado() {
        show(UpdateUiState.Checking)

        title().assertIsDisplayed()
        compose.onNodeWithText(str(R.string.update_checking)).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.action_cancel)).performClick()
        assertThat(dismissed).isEqualTo(1)
    }

    @Test
    fun emDiaDizAVersaoInstaladaEFecha() {
        show(UpdateUiState.UpToDate)

        compose.onNodeWithText(str(R.string.update_up_to_date, "1.1.0")).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.action_close)).performClick()
        assertThat(dismissed).isEqualTo(1)
    }

    @Test
    fun versaoNovaAvisaAsVersoesEOTamanho() {
        show(UpdateUiState.Available(release))

        val message = str(R.string.update_available, "1.2.0", "1.1.0") + "\n\n" + str(R.string.update_available_size, "1,5")
        compose.onNodeWithText(message).assertIsDisplayed()
    }

    @Test
    fun versaoNovaBaixaOuAdia() {
        show(UpdateUiState.Available(release))

        compose.onNodeWithText(button(R.string.update_action_download)).performClick()
        compose.onNodeWithText(button(R.string.update_action_later)).performClick()

        assertThat(downloaded).isEqualTo(1)
        assertThat(dismissed).isEqualTo(1)
    }

    @Test
    fun versaoSemTamanhoNaoFalaDeTamanho() {
        show(UpdateUiState.Available(release.copy(sizeBytes = 0)))

        compose.onNodeWithText(str(R.string.update_available, "1.2.0", "1.1.0")).assertIsDisplayed()
    }

    @Test
    fun baixandoMostraAPorcentagemEPodeCancelar() {
        show(UpdateUiState.Downloading(release, downloaded = 500, total = 1_000))

        compose.onNodeWithText(str(R.string.update_downloading, "1.2.0")).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.update_progress, 50)).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.action_cancel)).performClick()
        assertThat(dismissed).isEqualTo(1)
    }

    @Test
    fun baixandoSemOTamanhoTotalNaoMostraPorcentagem() {
        show(UpdateUiState.Downloading(release, downloaded = 500, total = 0))

        compose.onNodeWithText(str(R.string.update_downloading, "1.2.0")).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.update_progress, 0)).assertDoesNotExist()
    }

    @Test
    fun baixadoEPermitidoInstalarEntregaOArquivo() {
        show(UpdateUiState.ReadyToInstall(release, apk), canInstall = true)

        compose.onNodeWithText(str(R.string.update_ready, "1.2.0")).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.update_action_install)).performClick()

        assertThat(installed).isEqualTo(apk)
    }

    @Test
    fun baixadoSemPermissaoExplicaOQueLiberarNoAndroid() {
        show(UpdateUiState.ReadyToInstall(release, apk), canInstall = false)

        val message = str(R.string.update_ready, "1.2.0") + "\n\n" + str(R.string.update_needs_permission)
        compose.onNodeWithText(message).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.update_action_install)).performClick()
        assertThat(installed).isEqualTo(apk)
    }

    @Test
    fun falhaNaVerificacaoPedeParaTentarDeNovo() {
        show(UpdateUiState.CheckFailed)

        compose.onNodeWithText(str(R.string.update_check_failed)).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.update_action_retry)).performClick()
        compose.onNodeWithText(button(R.string.action_close)).performClick()

        assertThat(checked).isEqualTo(1)
        assertThat(dismissed).isEqualTo(1)
    }

    @Test
    fun falhaNoDownloadPedeParaTentarDeNovo() {
        show(UpdateUiState.DownloadFailed(release))

        compose.onNodeWithText(str(R.string.update_download_failed, "1.2.0")).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.update_action_retry)).performClick()

        assertThat(downloaded).isEqualTo(1)
    }

    @Test
    fun omesmoDialogoAcompanhaAsEtapas() {
        show(UpdateUiState.Available(release))
        compose.onNodeWithText(button(R.string.update_action_download)).assertIsDisplayed()

        state = UpdateUiState.Downloading(release, downloaded = 250, total = 1_000)
        compose.onNodeWithText(str(R.string.update_progress, 25)).assertIsDisplayed()
        compose.onNodeWithText(button(R.string.update_action_download)).assertDoesNotExist()

        state = UpdateUiState.ReadyToInstall(release, apk)
        compose.onNodeWithText(button(R.string.update_action_install)).assertIsDisplayed()

        state = UpdateUiState.Idle
        title().assertDoesNotExist()
    }
}
