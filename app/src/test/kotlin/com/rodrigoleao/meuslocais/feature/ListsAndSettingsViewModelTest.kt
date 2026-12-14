package com.rodrigoleao.meuslocais.feature

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.MainDispatcherRule
import com.rodrigoleao.meuslocais.domain.FakeLocationRepository
import com.rodrigoleao.meuslocais.domain.FakeSettingsRepository
import com.rodrigoleao.meuslocais.domain.location
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DeleteLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetFavoriteLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveThemeUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetThemeUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import com.rodrigoleao.meuslocais.feature.favorites.FavoritesViewModel
import com.rodrigoleao.meuslocais.feature.settings.ManageLocationsViewModel
import com.rodrigoleao.meuslocais.feature.settings.SettingsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListsAndSettingsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeLocationRepository(
        listOf(
            location(id = 1, name = "Casa", sortOrder = 0, isFavorite = true),
            location(id = 2, name = "Trabalho", sortOrder = 1),
            location(id = 3, name = "Academia", sortOrder = 2, isFavorite = true),
        ),
    )

    private fun <T> TestScope.collecting(flow: StateFlow<T>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect() }
    }

    // --- Favoritos ---

    private val settings = FakeSettingsRepository()

    private fun favoritesViewModel() = FavoritesViewModel(
        GetFavoriteLocationsUseCase(repository),
        ToggleFavoriteUseCase(repository),
        BuildDirectionsUrlUseCase(),
        ObserveGridColumnsUseCase(settings),
    )

    private fun settingsViewModel() = SettingsViewModel(
        ObserveThemeUseCase(settings),
        SetThemeUseCase(settings),
        ObserveGridColumnsUseCase(settings),
        SetGridColumnsUseCase(settings),
    )

    @Test
    fun `favoritos mostra so os favoritos na ordem da grade`() = runTest {
        val viewModel = favoritesViewModel()
        collecting(viewModel.uiState)

        assertThat(viewModel.uiState.value.locations.map { it.name }).containsExactly("Casa", "Academia").inOrder()
        assertThat(viewModel.uiState.value.isLoading).isFalse()
    }

    @Test
    fun `desfavoritar tira o local da lista de favoritos`() = runTest {
        val viewModel = favoritesViewModel()
        collecting(viewModel.uiState)

        viewModel.onToggleFavorite(1)

        assertThat(viewModel.uiState.value.locations.map { it.name }).containsExactly("Academia")
    }

    // --- Gerenciar locais ---

    @Test
    fun `gerenciar lista todos e exclui`() = runTest {
        val viewModel = ManageLocationsViewModel(GetLocationsUseCase(repository), DeleteLocationUseCase(repository), BuildDirectionsUrlUseCase())
        collecting(viewModel.uiState)
        assertThat(viewModel.uiState.value.locations).hasSize(3)

        viewModel.onDelete(2)

        assertThat(viewModel.uiState.value.locations.map { it.name }).containsExactly("Casa", "Academia").inOrder()
    }

    // --- Ajustes ---

    @Test
    fun `o tema padrao e o noturno`() = runTest {
        val viewModel = settingsViewModel()
        collecting(viewModel.themeMode)

        assertThat(viewModel.themeMode.value).isEqualTo(ThemeMode.NIGHT)
    }

    @Test
    fun `escolher o tema dia grava e a tela acompanha`() = runTest {
        val viewModel = settingsViewModel()
        collecting(viewModel.themeMode)

        viewModel.onThemeSelected(ThemeMode.DAY)

        assertThat(viewModel.themeMode.value).isEqualTo(ThemeMode.DAY)
    }

    @Test
    fun `a grade padrao tem duas colunas`() = runTest {
        val viewModel = settingsViewModel()
        collecting(viewModel.gridColumns)

        assertThat(viewModel.gridColumns.value).isEqualTo(GridColumns.TWO)
    }

    @Test
    fun `escolher tres e depois quatro colunas grava e a tela acompanha`() = runTest {
        val viewModel = settingsViewModel()
        collecting(viewModel.gridColumns)

        viewModel.onGridColumnsSelected(GridColumns.THREE)
        assertThat(viewModel.gridColumns.value).isEqualTo(GridColumns.THREE)

        viewModel.onGridColumnsSelected(GridColumns.FOUR)
        assertThat(viewModel.gridColumns.value).isEqualTo(GridColumns.FOUR)
        assertThat(settings.gridColumns.first()).isEqualTo(GridColumns.FOUR)
    }

    @Test
    fun `mudar as colunas nao mexe no tema`() = runTest {
        val viewModel = settingsViewModel()
        collecting(viewModel.themeMode)

        viewModel.onGridColumnsSelected(GridColumns.FOUR)

        assertThat(viewModel.themeMode.value).isEqualTo(ThemeMode.NIGHT)
    }

    // --- Colunas em Favoritos ---

    @Test
    fun `favoritos usa as colunas escolhidas`() = runTest {
        settings.setGridColumns(GridColumns.THREE)
        val viewModel = favoritesViewModel()
        collecting(viewModel.uiState)

        assertThat(viewModel.uiState.value.columns).isEqualTo(GridColumns.THREE)

        settings.setGridColumns(GridColumns.FOUR)

        assertThat(viewModel.uiState.value.columns).isEqualTo(GridColumns.FOUR)
        assertThat(viewModel.uiState.value.locations.map { it.name }).containsExactly("Casa", "Academia").inOrder()
    }
}
