package com.rodrigoleao.meuslocais.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ReorderLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.common.toUi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    /** Locais já filtrados pela busca, na ordem da grade. */
    val locations: List<LocationUi> = emptyList(),
    /** Quantidade total salva, sem filtro: separa "mapa vazio" de "busca sem resultado". */
    val totalCount: Int = 0,
    val columns: GridColumns = GridColumns.DEFAULT,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    getLocations: GetLocationsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val reorderLocations: ReorderLocationsUseCase,
    private val buildDirectionsUrl: BuildDirectionsUrlUseCase,
    observeGridColumns: ObserveGridColumnsUseCase,
) : ViewModel() {

    private val _query = MutableStateFlow("")

    /** Texto da busca, separado do [uiState] para o campo de texto atualizar na hora. */
    val query: StateFlow<String> = _query

    val uiState: StateFlow<HomeUiState> = combine(
        getLocations(),
        _query.flatMapLatest { getLocations(it) },
        observeGridColumns(),
    ) { all, shown, columns ->
        HomeUiState(
            locations = shown.map { it.toUi(buildDirectionsUrl) },
            totalCount = all.size,
            columns = columns,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onToggleFavorite(id: Long) {
        viewModelScope.launch { toggleFavorite(id) }
    }

    /** Grava a nova ordem da grade (todos os ids, na ordem final). */
    fun onReorder(orderedIds: List<Long>) {
        viewModelScope.launch { reorderLocations(orderedIds) }
    }
}
