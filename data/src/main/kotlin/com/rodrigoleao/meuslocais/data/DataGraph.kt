package com.rodrigoleao.meuslocais.data

import android.content.Context
import com.rodrigoleao.meuslocais.data.local.MeusLocaisDatabase
import com.rodrigoleao.meuslocais.data.network.HttpMapsLinkResolver
import com.rodrigoleao.meuslocais.data.repository.LocationRepositoryImpl
import com.rodrigoleao.meuslocais.data.settings.SettingsRepositoryImpl
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository
import com.rodrigoleao.meuslocais.domain.repository.MapsLinkResolver
import com.rodrigoleao.meuslocais.domain.repository.SettingsRepository

/**
 * Ponto de entrada do módulo de dados: monta as implementações a partir de um [Context].
 * O app só enxerga as interfaces do domínio, então Room e DataStore ficam escondidos aqui dentro.
 */
class DataGraph(context: Context) {
    private val database = MeusLocaisDatabase.create(context)

    val locationRepository: LocationRepository = LocationRepositoryImpl(database.locationDao())
    val settingsRepository: SettingsRepository =
        SettingsRepositoryImpl(SettingsRepositoryImpl.createDataStore(context))
    val mapsLinkResolver: MapsLinkResolver = HttpMapsLinkResolver()
}
