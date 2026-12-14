package com.rodrigoleao.meuslocais

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.usecase.ObserveThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(observeTheme: ObserveThemeUseCase) : ViewModel() {

    /** `null` enquanto a preferência de tema ainda não foi lida: a abertura do sistema espera por isso. */
    val themeMode: StateFlow<ThemeMode?> =
        observeTheme().stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
