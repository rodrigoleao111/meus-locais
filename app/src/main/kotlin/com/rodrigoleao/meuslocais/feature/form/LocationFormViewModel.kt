package com.rodrigoleao.meuslocais.feature.form

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError
import com.rodrigoleao.meuslocais.domain.maps.MapsUrls
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.usecase.AddLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationByIdUseCase
import com.rodrigoleao.meuslocais.domain.usecase.NameError
import com.rodrigoleao.meuslocais.domain.usecase.SaveLocationResult
import com.rodrigoleao.meuslocais.domain.usecase.UpdateLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ValidateMapsLinkUseCase
import com.rodrigoleao.meuslocais.navigation.ARG_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class FormUiState(
    val isEditing: Boolean = false,
    /** Na edição, enquanto o local salvo ainda está sendo lido do banco. */
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: NameError? = null,
    val linkError: MapsLinkError? = null,
    /** Verificação rápida (só o formato) enquanto o usuário digita; a validação completa é ao salvar. */
    val linkRecognized: Boolean = false,
)

/** Acontecimentos pontuais que a tela transforma em navegação ou aviso. */
sealed interface FormEvent {
    data class Saved(val wasEditing: Boolean) : FormEvent
    data object NotFound : FormEvent
    data object SaveFailed : FormEvent
    data object ClipboardEmpty : FormEvent
    data object ClipboardHasNoLink : FormEvent
}

/**
 * Formulário de novo local e de edição (a rota com `id` é a edição). Os textos e o ícone ficam no
 * [SavedStateHandle]: sobrevivem à morte do processo, o que importa porque o usuário costuma sair
 * para o Google Maps para copiar o link e voltar.
 */
@HiltViewModel
class LocationFormViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val addLocation: AddLocationUseCase,
    private val updateLocation: UpdateLocationUseCase,
    private val getLocationById: GetLocationByIdUseCase,
    private val validateLink: ValidateMapsLinkUseCase,
) : ViewModel() {

    private val locationId: Long? = savedStateHandle.get<Long>(ARG_ID)

    // Estados separados do uiState para o campo de texto refletir cada tecla na hora.
    val name: StateFlow<String> = savedStateHandle.getStateFlow(KEY_NAME, "")
    val link: StateFlow<String> = savedStateHandle.getStateFlow(KEY_LINK, "")

    val iconId: StateFlow<String> = savedStateHandle.getStateFlow(KEY_ICON, Location.DEFAULT_ICON_ID)

    private val _uiState = MutableStateFlow(
        FormUiState(isEditing = locationId != null, isLoading = locationId != null),
    )
    val uiState: StateFlow<FormUiState> = _uiState.asStateFlow()

    private val _events = Channel<FormEvent>(Channel.BUFFERED)
    val events: Flow<FormEvent> = _events.receiveAsFlow()

    init {
        if (locationId != null) loadExisting(locationId)
    }

    private fun loadExisting(id: Long) {
        viewModelScope.launch {
            val location = getLocationById(id).first()
            if (location == null) {
                _uiState.update { it.copy(isLoading = false) }
                _events.send(FormEvent.NotFound)
                return@launch
            }
            // Se o processo foi recriado, o que o usuário já digitou vale mais que o que está no banco.
            if (savedStateHandle.get<Boolean>(KEY_LOADED) != true) {
                savedStateHandle[KEY_NAME] = location.name
                savedStateHandle[KEY_LINK] = location.mapsUrl
                savedStateHandle[KEY_ICON] = location.iconId
                savedStateHandle[KEY_LOADED] = true
            }
            _uiState.update {
                it.copy(isLoading = false, linkRecognized = validateLink.looksLikeMapsLink(link.value))
            }
        }
    }

    fun onNameChange(value: String) {
        savedStateHandle[KEY_NAME] = value.take(Location.NAME_MAX_LENGTH)
        _uiState.update { it.copy(nameError = null) }
    }

    fun onIconChange(iconId: String) {
        savedStateHandle[KEY_ICON] = iconId
    }

    fun onLinkChange(value: String) {
        savedStateHandle[KEY_LINK] = value
        _uiState.update { it.copy(linkError = null, linkRecognized = validateLink.looksLikeMapsLink(value)) }
    }

    /** Recebe o texto da área de transferência; só aceita se tiver um link do Google Maps. */
    fun onPaste(clipboardText: String?) {
        val text = clipboardText?.trim().orEmpty()
        viewModelScope.launch {
            when {
                text.isEmpty() -> _events.send(FormEvent.ClipboardEmpty)
                !validateLink.looksLikeMapsLink(text) -> _events.send(FormEvent.ClipboardHasNoLink)
                else -> onLinkChange(MapsUrls.extractUrl(text) ?: text)
            }
        }
    }

    fun onSave() {
        val current = _uiState.value
        if (current.isSaving || current.isLoading) return
        _uiState.update { it.copy(isSaving = true, nameError = null, linkError = null) }

        viewModelScope.launch {
            val result = try {
                if (locationId == null) {
                    addLocation(name.value, link.value, iconId.value)
                } else {
                    updateLocation(locationId, name.value, link.value, iconId.value)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            when (result) {
                // Mantém "salvando" ligado: o botão fica travado até a tela fechar, sem duplicar o cadastro.
                is SaveLocationResult.Success -> _events.send(FormEvent.Saved(wasEditing = locationId != null))

                is SaveLocationResult.Invalid -> _uiState.update {
                    it.copy(isSaving = false, nameError = result.nameError, linkError = result.linkError)
                }

                SaveLocationResult.NotFound -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(FormEvent.NotFound)
                }

                null -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(FormEvent.SaveFailed)
                }
            }
        }
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_LINK = "link"
        const val KEY_ICON = "icon"
        const val KEY_LOADED = "loaded"
    }
}
