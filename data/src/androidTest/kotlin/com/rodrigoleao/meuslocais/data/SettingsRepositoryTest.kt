package com.rodrigoleao.meuslocais.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.data.settings.SettingsRepositoryImpl
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var file: File

    @Before
    fun setUp() {
        file = File.createTempFile("settings_test", ".preferences_pb").also { it.delete() }
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    private fun newDataStore() = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    private fun newRepository() = SettingsRepositoryImpl(newDataStore())

    @Test
    fun temaPadraoENoite() = runTest {
        assertThat(newRepository().themeMode.first()).isEqualTo(ThemeMode.NIGHT)
    }

    @Test
    fun temaEscolhidoEPersistido() = runTest {
        val repository = newRepository()

        repository.setThemeMode(ThemeMode.DAY)

        assertThat(repository.themeMode.first()).isEqualTo(ThemeMode.DAY)
    }

    @Test
    fun colunasPadraoSaoDuas() = runTest {
        assertThat(newRepository().gridColumns.first()).isEqualTo(GridColumns.TWO)
    }

    @Test
    fun colunasEscolhidasSaoPersistidas() = runTest {
        val repository = newRepository()

        repository.setGridColumns(GridColumns.FOUR)

        assertThat(repository.gridColumns.first()).isEqualTo(GridColumns.FOUR)
    }

    @Test
    fun colunasComValorForaDasOpcoesVoltamAoPadrao() = runTest {
        val dataStore = newDataStore()
        dataStore.edit { it[intPreferencesKey("grid_columns")] = 7 }

        assertThat(SettingsRepositoryImpl(dataStore).gridColumns.first()).isEqualTo(GridColumns.TWO)
    }

    @Test
    fun colunasETemaSaoIndependentes() = runTest {
        val repository = newRepository()

        repository.setGridColumns(GridColumns.THREE)
        repository.setThemeMode(ThemeMode.DAY)

        assertThat(repository.gridColumns.first()).isEqualTo(GridColumns.THREE)
        assertThat(repository.themeMode.first()).isEqualTo(ThemeMode.DAY)
    }
}
