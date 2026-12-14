package com.rodrigoleao.meuslocais.feature.details

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DeleteLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationByIdUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import com.rodrigoleao.meuslocais.navigation.ARG_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DetailsUi(
    val id: Long,
    val name: String,
    val iconId: String,
    val isFavorite: Boolean,
    /** Endereço, nome do lugar ou "lat,lng" usado para montar a rota; `null` se o link não deu um destino. */
    val destination: String?,
    val routeUrl: String?,
    val createdAt: Long,
    val travelMode: TravelMode,
)

sealed interface DetailsState {
    data object Loading : DetailsState

    /** O local foi excluído (aqui ou em outro lugar): a tela deve fechar. */
    data object NotFound : DetailsState

    data class Content(val location: DetailsUi) : DetailsState
}

@HiltViewModel
class DetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getLocationById: GetLocationByIdUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val deleteLocation: DeleteLocationUseCase,
    private val buildDirectionsUrl: BuildDirectionsUrlUseCase,
) : ViewModel() {

    private val id: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID)) { "Detalhes abertos sem id" }

    val uiState: StateFlow<DetailsState> = getLocationById(id)
        .map { location ->
            if (location == null) DetailsState.NotFound else DetailsState.Content(location.toDetailsUi())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailsState.Loading)

    fun onToggleFavorite() {
        viewModelScope.launch { toggleFavorite(id) }
    }

    fun onDelete() {
        viewModelScope.launch { deleteLocation(id) }
    }

    private fun Location.toDetailsUi() = DetailsUi(
        id = id,
        name = name,
        iconId = iconId,
        isFavorite = isFavorite,
        destination = destination,
        routeUrl = buildDirectionsUrl(this),
        createdAt = createdAt,
        travelMode = travelMode,
    )
}
