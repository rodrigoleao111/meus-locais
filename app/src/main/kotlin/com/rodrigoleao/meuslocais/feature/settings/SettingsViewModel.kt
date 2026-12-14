package com.rodrigoleao.meuslocais.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveThemeUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeTheme: ObserveThemeUseCase,
    private val setTheme: SetThemeUseCase,
    observeGridColumns: ObserveGridColumnsUseCase,
    private val setGridColumns: SetGridColumnsUseCase,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> =
        observeTheme().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.NIGHT)

    val gridColumns: StateFlow<GridColumns> =
        observeGridColumns().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GridColumns.DEFAULT)

    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch { setTheme(mode) }
    }

    fun onGridColumnsSelected(columns: GridColumns) {
        viewModelScope.launch { setGridColumns(columns) }
    }
}
