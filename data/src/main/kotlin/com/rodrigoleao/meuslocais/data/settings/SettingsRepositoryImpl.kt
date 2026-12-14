package com.rodrigoleao.meuslocais.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.domain.repository.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Preferências em DataStore. Um valor desconhecido ou arquivo ilegível volta ao padrão de cada preferência. */
class SettingsRepositoryImpl(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

    override val themeMode: Flow<ThemeMode> = preferences
        .map { prefs -> ThemeMode.entries.firstOrNull { it.name == prefs[THEME_KEY] } ?: ThemeMode.NIGHT }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_KEY] = mode.name }
    }

    override val gridColumns: Flow<GridColumns> = preferences
        .map { prefs -> GridColumns.fromCount(prefs[GRID_COLUMNS_KEY]) }
        .distinctUntilChanged()

    override suspend fun setGridColumns(columns: GridColumns) {
        dataStore.edit { it[GRID_COLUMNS_KEY] = columns.count }
    }

    companion object {
        private val THEME_KEY = stringPreferencesKey("theme_mode")
        private val GRID_COLUMNS_KEY = intPreferencesKey("grid_columns")

        /** Deve existir uma única instância por arquivo; o app a mantém como singleton. */
        fun createDataStore(context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(produceFile = { context.applicationContext.preferencesDataStoreFile("settings") })
    }
}
