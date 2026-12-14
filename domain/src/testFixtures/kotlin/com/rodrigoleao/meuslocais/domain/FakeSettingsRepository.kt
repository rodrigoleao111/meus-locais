package com.rodrigoleao.meuslocais.domain

import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Preferências em memória, com os mesmos padrões do DataStore. */
class FakeSettingsRepository(
    theme: ThemeMode = ThemeMode.NIGHT,
    columns: GridColumns = GridColumns.DEFAULT,
) : SettingsRepository {

    private val themeState = MutableStateFlow(theme)
    private val columnsState = MutableStateFlow(columns)

    override val themeMode: Flow<ThemeMode> = themeState

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeState.value = mode
    }

    override val gridColumns: Flow<GridColumns> = columnsState

    override suspend fun setGridColumns(columns: GridColumns) {
        columnsState.value = columns
    }
}
