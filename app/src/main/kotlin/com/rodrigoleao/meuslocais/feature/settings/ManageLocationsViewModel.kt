package com.rodrigoleao.meuslocais.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DeleteLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.common.toUi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ManageUiState(
    val locations: List<LocationUi> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class ManageLocationsViewModel @Inject constructor(
    getLocations: GetLocationsUseCase,
    private val deleteLocation: DeleteLocationUseCase,
    private val buildDirectionsUrl: BuildDirectionsUrlUseCase,
) : ViewModel() {

    val uiState: StateFlow<ManageUiState> = getLocations()
        .map { all -> ManageUiState(all.map { it.toUi(buildDirectionsUrl) }, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ManageUiState())

    fun onDelete(id: Long) {
        viewModelScope.launch { deleteLocation(id) }
    }
}
