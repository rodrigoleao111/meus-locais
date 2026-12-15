package com.rodrigoleao.meuslocais.feature

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.MainDispatcherRule
import com.rodrigoleao.meuslocais.domain.FakeUpdateRepository
import com.rodrigoleao.meuslocais.domain.appRelease
import com.rodrigoleao.meuslocais.domain.usecase.CheckForUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DownloadUpdateUseCase
import com.rodrigoleao.meuslocais.feature.settings.UpdateUiState
import com.rodrigoleao.meuslocais.feature.settings.UpdateViewModel
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test

class UpdateViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val release = appRelease("1.2.0")
    private val apk = File("meus-locais-1.2.0.apk")
    private val repository = FakeUpdateRepository(latest = release, downloaded = apk)

    private fun viewModel(currentVersion: String = "1.1.0") = UpdateViewModel(
        CheckForUpdateUseCase(repository, currentVersion),
        DownloadUpdateUseCase(repository),
    )

    @Test
    fun `comeca sem nada para mostrar`() {
        assertThat(viewModel().state.value).isEqualTo(UpdateUiState.Idle)
    }

    // --- Verificar ---

    @Test
    fun `release mais nova e avisada`() {
        val viewModel = viewModel()

        viewModel.check()

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Available(release))
    }

    @Test
    fun `sem versao nova o app esta em dia`() {
        val viewModel = viewModel(currentVersion = "1.2.0")

        viewModel.check()

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.UpToDate)
    }

    @Test
    fun `sem resposta do GitHub a verificacao falha e da para tentar de novo`() {
        repository.latest = null
        val viewModel = viewModel()

        viewModel.check()
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.CheckFailed)

        repository.latest = release
        viewModel.check()
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Available(release))
    }

    @Test
    fun `enquanto procura o estado e procurando e um segundo toque nao procura de novo`() {
        repository.checkGate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.check()
        viewModel.check()

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Checking)
        assertThat(repository.checkCalls).isEqualTo(1)

        repository.checkGate!!.complete(Unit)
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Available(release))
    }

    @Test
    fun `fechar enquanto procura cancela e o resultado atrasado nao reabre o dialogo`() {
        repository.checkGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.check()

        viewModel.dismiss()
        repository.checkGate!!.complete(Unit)

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Idle)
    }

    // --- Baixar ---

    @Test
    fun `baixar leva ao arquivo pronto para instalar`() {
        val viewModel = viewModel()
        viewModel.check()

        viewModel.download()

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.ReadyToInstall(release, apk))
        assertThat(repository.downloadCalls).isEqualTo(1)
    }

    @Test
    fun `o andamento aparece enquanto baixa`() {
        repository.progress = listOf(100L to 1_000L, 400L to 1_000L)
        repository.downloadGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.check()

        viewModel.download()

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Downloading(release, downloaded = 400, total = 1_000))

        repository.downloadGate!!.complete(Unit)
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.ReadyToInstall(release, apk))
    }

    @Test
    fun `um segundo toque em baixar nao baixa de novo`() {
        repository.downloadGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.check()

        viewModel.download()
        viewModel.download()

        assertThat(repository.downloadCalls).isEqualTo(1)
    }

    @Test
    fun `download que falha avisa e a segunda tentativa pode dar certo`() {
        repository.downloaded = null
        val viewModel = viewModel()
        viewModel.check()

        viewModel.download()
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.DownloadFailed(release))

        repository.downloaded = apk
        viewModel.download()
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.ReadyToInstall(release, apk))
        assertThat(repository.downloadCalls).isEqualTo(2)
    }

    @Test
    fun `cancelar durante o download volta ao inicio e o andamento atrasado nao reabre o dialogo`() {
        repository.progress = listOf(100L to 1_000L)
        repository.downloadGate = CompletableDeferred()
        val viewModel = viewModel()
        viewModel.check()
        viewModel.download()

        viewModel.dismiss()
        repository.downloadGate!!.complete(Unit)

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Idle)
    }

    @Test
    fun `baixar sem uma versao avisada nao faz nada`() {
        val viewModel = viewModel()

        viewModel.download()
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Idle)

        viewModel.check()
        viewModel.dismiss()
        viewModel.download()
        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Idle)
        assertThat(repository.downloadCalls).isEqualTo(0)
    }

    @Test
    fun `depois de fechar da para verificar de novo`() {
        val viewModel = viewModel()
        viewModel.check()
        viewModel.dismiss()

        viewModel.check()

        assertThat(viewModel.state.value).isEqualTo(UpdateUiState.Available(release))
    }
}
