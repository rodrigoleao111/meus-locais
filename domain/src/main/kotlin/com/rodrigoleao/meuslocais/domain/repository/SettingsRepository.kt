package com.rodrigoleao.meuslocais.domain.repository

import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** Preferências do usuário. A implementação (DataStore) vive na camada Data. */
interface SettingsRepository {
    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    val gridColumns: Flow<GridColumns>

    suspend fun setGridColumns(columns: GridColumns)
}
