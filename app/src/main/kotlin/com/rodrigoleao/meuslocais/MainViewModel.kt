package com.rodrigoleao.meuslocais

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.usecase.ObserveThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(observeTheme: ObserveThemeUseCase) : ViewModel() {

    /** `null` enquanto a preferência de tema ainda não foi lida: a abertura do sistema espera por isso. */
    val themeMode: StateFlow<ThemeMode?> =
        observeTheme().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _sharedText = MutableStateFlow<String?>(null)

    /** Texto que outro app (o Maps) compartilhou com o Meus Locais e que ainda não abriu o cadastro. */
    val sharedText: StateFlow<String?> = _sharedText.asStateFlow()

    fun onSharedText(text: String) {
        _sharedText.value = text
    }

    /** Chamado quando o cadastro já foi aberto com o texto, para não abri-lo de novo. */
    fun onSharedTextHandled() {
        _sharedText.value = null
    }
}
