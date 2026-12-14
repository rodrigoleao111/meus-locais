package com.rodrigoleao.meuslocais.feature.details

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.MainDispatcherRule
import com.rodrigoleao.meuslocais.domain.FakeLocationRepository
import com.rodrigoleao.meuslocais.domain.location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DeleteLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationByIdUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeLocationRepository(
        listOf(location(id = 7, name = "Academia", iconId = "gym", destination = "Smart Fit")),
    )

    private fun TestScope.viewModel(id: Long = 7): DetailsViewModel {
        val viewModel = DetailsViewModel(
            savedStateHandle = SavedStateHandle(mapOf("id" to id)),
            getLocationById = GetLocationByIdUseCase(repository),
            toggleFavorite = ToggleFavoriteUseCase(repository),
            deleteLocation = DeleteLocationUseCase(repository),
            buildDirectionsUrl = BuildDirectionsUrlUseCase(),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun `mostra o local pedido com destino e rota`() = runTest {
        val viewModel = viewModel()

        val content = viewModel.uiState.value as DetailsState.Content

        assertThat(content.location.name).isEqualTo("Academia")
        assertThat(content.location.iconId).isEqualTo("gym")
        assertThat(content.location.destination).isEqualTo("Smart Fit")
        assertThat(content.location.routeUrl).startsWith("https://www.google.com/maps/dir/?api=1")
    }

    @Test
    fun `o modo de transporte do local aparece nos detalhes e na rota`() = runTest {
        repository.update(location(id = 7, name = "Academia", destination = "Smart Fit", travelMode = TravelMode.BICYCLING))
        val viewModel = viewModel()

        val content = viewModel.uiState.value as DetailsState.Content

        assertThat(content.location.travelMode).isEqualTo(TravelMode.BICYCLING)
        assertThat(content.location.routeUrl).endsWith("&travelmode=bicycling")
    }

    @Test
    fun `local sem modo salvo abre a rota de carro`() = runTest {
        val viewModel = viewModel()

        val content = viewModel.uiState.value as DetailsState.Content

        assertThat(content.location.travelMode).isEqualTo(TravelMode.DRIVING)
        assertThat(content.location.routeUrl).endsWith("&travelmode=driving")
    }

    @Test
    fun `id que nao existe vira NotFound`() = runTest {
        val viewModel = viewModel(id = 99)

        assertThat(viewModel.uiState.value).isEqualTo(DetailsState.NotFound)
    }

    @Test
    fun `favoritar atualiza a tela`() = runTest {
        val viewModel = viewModel()

        viewModel.onToggleFavorite()

        assertThat((viewModel.uiState.value as DetailsState.Content).location.isFavorite).isTrue()
    }

    @Test
    fun `excluir remove o local e a tela passa a NotFound`() = runTest {
        val viewModel = viewModel()

        viewModel.onDelete()

        assertThat(repository.current).isEmpty()
        assertThat(viewModel.uiState.value).isEqualTo(DetailsState.NotFound)
    }
}
