package com.rodrigoleao.meuslocais.feature.home

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.MainDispatcherRule
import com.rodrigoleao.meuslocais.domain.FakeLocationRepository
import com.rodrigoleao.meuslocais.domain.FakeSettingsRepository
import com.rodrigoleao.meuslocais.domain.location
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ReorderLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeLocationRepository(
        listOf(
            location(id = 1, name = "Casa", sortOrder = 0),
            location(id = 2, name = "Café da Maria", sortOrder = 1),
            location(id = 3, name = "Academia", sortOrder = 2),
        ),
    )

    private val settings = FakeSettingsRepository()

    private fun viewModel() = HomeViewModel(
        getLocations = GetLocationsUseCase(repository),
        toggleFavorite = ToggleFavoriteUseCase(repository),
        reorderLocations = ReorderLocationsUseCase(repository),
        buildDirectionsUrl = BuildDirectionsUrlUseCase(),
        observeGridColumns = ObserveGridColumnsUseCase(settings),
    )

    /** `uiState` só roda com alguém coletando (WhileSubscribed). */
    private fun TestScope.collecting(viewModel: HomeViewModel): HomeViewModel {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    @Test
    fun `comeca carregando e depois mostra os locais na ordem da grade com a rota pronta`() = runTest {
        val viewModel = viewModel()
        assertThat(viewModel.uiState.value.isLoading).isTrue()

        collecting(viewModel)
        val state = viewModel.uiState.value

        assertThat(state.isLoading).isFalse()
        assertThat(state.totalCount).isEqualTo(3)
        assertThat(state.locations.map { it.name }).containsExactly("Casa", "Café da Maria", "Academia").inOrder()
        assertThat(state.locations.first().routeUrl).startsWith("https://www.google.com/maps/dir/?api=1&destination=")
    }

    @Test
    fun `cada card abre a rota no modo de transporte do seu local`() = runTest {
        repository.update(location(id = 2, name = "Café da Maria", sortOrder = 1, travelMode = TravelMode.WALKING))
        repository.update(location(id = 3, name = "Academia", sortOrder = 2, travelMode = TravelMode.TRANSIT))
        val viewModel = collecting(viewModel())

        val modes = viewModel.uiState.value.locations.map { it.routeUrl!!.substringAfter("travelmode=") }

        assertThat(modes).containsExactly("driving", "walking", "transit").inOrder()
    }

    @Test
    fun `a busca ignora acento e caixa mas o total continua o mesmo`() = runTest {
        val viewModel = collecting(viewModel())

        viewModel.onQueryChange("CAFE")

        assertThat(viewModel.query.value).isEqualTo("CAFE")
        assertThat(viewModel.uiState.value.locations.map { it.name }).containsExactly("Café da Maria")
        assertThat(viewModel.uiState.value.totalCount).isEqualTo(3)
    }

    @Test
    fun `busca sem resultado devolve lista vazia sem apagar o total`() = runTest {
        val viewModel = collecting(viewModel())

        viewModel.onQueryChange("zzz")

        assertThat(viewModel.uiState.value.locations).isEmpty()
        assertThat(viewModel.uiState.value.totalCount).isEqualTo(3)
    }

    @Test
    fun `favoritar atualiza o local na grade`() = runTest {
        val viewModel = collecting(viewModel())

        viewModel.onToggleFavorite(2)

        assertThat(viewModel.uiState.value.locations.first { it.id == 2L }.isFavorite).isTrue()
        assertThat(viewModel.uiState.value.locations.first { it.id == 1L }.isFavorite).isFalse()
    }

    @Test
    fun `reordenar grava a nova ordem`() = runTest {
        val viewModel = collecting(viewModel())

        viewModel.onReorder(listOf(3, 1, 2))

        assertThat(viewModel.uiState.value.locations.map { it.id }).containsExactly(3L, 1L, 2L).inOrder()
        assertThat(repository.current.map { it.id }).containsExactly(3L, 1L, 2L).inOrder()
    }

    @Test
    fun `local sem destino utilizavel fica sem rota`() = runTest {
        val broken = FakeLocationRepository(
            listOf(location(id = 1, destination = null, latitude = null, longitude = null)),
        )
        val viewModel = HomeViewModel(
            GetLocationsUseCase(broken),
            ToggleFavoriteUseCase(broken),
            ReorderLocationsUseCase(broken),
            BuildDirectionsUrlUseCase(),
            ObserveGridColumnsUseCase(settings),
        )

        collecting(viewModel)

        assertThat(viewModel.uiState.value.locations.single().routeUrl).isNull()
    }

    @Test
    fun `mapa vazio tem total zero e nao esta carregando`() = runTest {
        val empty = FakeLocationRepository()
        val viewModel = HomeViewModel(
            GetLocationsUseCase(empty),
            ToggleFavoriteUseCase(empty),
            ReorderLocationsUseCase(empty),
            BuildDirectionsUrlUseCase(),
            ObserveGridColumnsUseCase(settings),
        )

        collecting(viewModel)

        assertThat(viewModel.uiState.value.totalCount).isEqualTo(0)
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun `a grade comeca com duas colunas`() = runTest {
        val viewModel = collecting(viewModel())

        assertThat(viewModel.uiState.value.columns).isEqualTo(GridColumns.TWO)
    }

    @Test
    fun `a grade ja abre com as colunas escolhidas antes de mostrar os locais`() = runTest {
        settings.setGridColumns(GridColumns.FOUR)
        val viewModel = viewModel()
        assertThat(viewModel.uiState.value.isLoading).isTrue()

        collecting(viewModel)

        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.uiState.value.columns).isEqualTo(GridColumns.FOUR)
    }

    @Test
    fun `mudar as colunas atualiza a grade sem mexer nos locais`() = runTest {
        val viewModel = collecting(viewModel())

        settings.setGridColumns(GridColumns.THREE)

        assertThat(viewModel.uiState.value.columns).isEqualTo(GridColumns.THREE)
        assertThat(viewModel.uiState.value.locations.map { it.name }).containsExactly("Casa", "Café da Maria", "Academia").inOrder()
    }
}
