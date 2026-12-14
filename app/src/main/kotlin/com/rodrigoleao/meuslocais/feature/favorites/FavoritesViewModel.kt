package com.rodrigoleao.meuslocais.feature.favorites

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetFavoriteLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.common.toUi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class FavoritesUiState(
    val locations: List<LocationUi> = emptyList(),
    val columns: GridColumns = GridColumns.DEFAULT,
    val isLoading: Boolean = true,
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    getFavorites: GetFavoriteLocationsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val buildDirectionsUrl: BuildDirectionsUrlUseCase,
    observeGridColumns: ObserveGridColumnsUseCase,
) : ViewModel() {

    val uiState: StateFlow<FavoritesUiState> = combine(getFavorites(), observeGridColumns()) { favorites, columns ->
        FavoritesUiState(favorites.map { it.toUi(buildDirectionsUrl) }, columns, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    fun onToggleFavorite(id: Long) {
        viewModelScope.launch { toggleFavorite(id) }
    }
}
