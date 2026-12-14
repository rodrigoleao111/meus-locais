package com.rodrigoleao.meuslocais

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.FakeSettingsRepository
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.usecase.ObserveThemeUseCase
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private fun viewModel(theme: ThemeMode = ThemeMode.NIGHT) =
        MainViewModel(ObserveThemeUseCase(FakeSettingsRepository(theme = theme)))

    @Test
    fun `o tema salvo e lido ao abrir`() {
        assertThat(viewModel(ThemeMode.DAY).themeMode.value).isEqualTo(ThemeMode.DAY)
    }

    @Test
    fun `sem compartilhamento nao ha texto pendente`() {
        assertThat(viewModel().sharedText.value).isNull()
    }

    @Test
    fun `o texto compartilhado fica pendente ate ser usado`() {
        val viewModel = viewModel()

        viewModel.onSharedText("Parque\nhttps://maps.app.goo.gl/AbCdEf123")
        assertThat(viewModel.sharedText.value).isEqualTo("Parque\nhttps://maps.app.goo.gl/AbCdEf123")

        viewModel.onSharedTextHandled()
        assertThat(viewModel.sharedText.value).isNull()
    }

    @Test
    fun `um segundo compartilhamento substitui o primeiro que ainda nao foi usado`() {
        val viewModel = viewModel()

        viewModel.onSharedText("Primeiro\nhttps://maps.app.goo.gl/AbCdEf123")
        viewModel.onSharedText("Segundo\nhttps://maps.app.goo.gl/XyZ987")

        assertThat(viewModel.sharedText.value).isEqualTo("Segundo\nhttps://maps.app.goo.gl/XyZ987")
    }
}
