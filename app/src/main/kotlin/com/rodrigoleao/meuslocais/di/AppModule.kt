package com.rodrigoleao.meuslocais.di

import android.content.Context
import com.rodrigoleao.meuslocais.BuildConfig
import com.rodrigoleao.meuslocais.data.DataGraph
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository
import com.rodrigoleao.meuslocais.domain.repository.MapsLinkResolver
import com.rodrigoleao.meuslocais.domain.repository.SettingsRepository
import com.rodrigoleao.meuslocais.domain.repository.UpdateRepository
import com.rodrigoleao.meuslocais.domain.usecase.AddLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.CheckForUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DeleteLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DownloadUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetFavoriteLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationByIdUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ObserveThemeUseCase
import com.rodrigoleao.meuslocais.domain.usecase.PlanShortcutsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ReorderLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetThemeUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import com.rodrigoleao.meuslocais.domain.usecase.UpdateLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ValidateMapsLinkUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Composição das dependências. `:domain` e `:data` não conhecem o Hilt: é aqui que as peças se ligam.
 * Os casos de uso não guardam estado, então são criados sob demanda.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun dataGraph(@ApplicationContext context: Context): DataGraph = DataGraph(context)

    @Provides
    fun locationRepository(graph: DataGraph): LocationRepository = graph.locationRepository

    @Provides
    fun settingsRepository(graph: DataGraph): SettingsRepository = graph.settingsRepository

    @Provides
    fun mapsLinkResolver(graph: DataGraph): MapsLinkResolver = graph.mapsLinkResolver

    @Provides
    fun updateRepository(graph: DataGraph): UpdateRepository = graph.updateRepository

    @Provides
    fun checkForUpdate(repository: UpdateRepository) = CheckForUpdateUseCase(repository, BuildConfig.VERSION_NAME)

    @Provides
    fun downloadUpdate(repository: UpdateRepository) = DownloadUpdateUseCase(repository)

    @Provides
    fun validateMapsLink(resolver: MapsLinkResolver) = ValidateMapsLinkUseCase(resolver)

    @Provides
    fun addLocation(repository: LocationRepository, validate: ValidateMapsLinkUseCase) =
        AddLocationUseCase(repository, validate)

    @Provides
    fun updateLocation(repository: LocationRepository, validate: ValidateMapsLinkUseCase) =
        UpdateLocationUseCase(repository, validate)

    @Provides
    fun getLocations(repository: LocationRepository) = GetLocationsUseCase(repository)

    @Provides
    fun getFavoriteLocations(repository: LocationRepository) = GetFavoriteLocationsUseCase(repository)

    @Provides
    fun getLocationById(repository: LocationRepository) = GetLocationByIdUseCase(repository)

    @Provides
    fun deleteLocation(repository: LocationRepository) = DeleteLocationUseCase(repository)

    @Provides
    fun toggleFavorite(repository: LocationRepository) = ToggleFavoriteUseCase(repository)

    @Provides
    fun reorderLocations(repository: LocationRepository) = ReorderLocationsUseCase(repository)

    @Provides
    fun buildDirectionsUrl() = BuildDirectionsUrlUseCase()

    @Provides
    fun planShortcuts() = PlanShortcutsUseCase()

    @Provides
    fun observeTheme(repository: SettingsRepository) = ObserveThemeUseCase(repository)

    @Provides
    fun setTheme(repository: SettingsRepository) = SetThemeUseCase(repository)

    @Provides
    fun observeGridColumns(repository: SettingsRepository) = ObserveGridColumnsUseCase(repository)

    @Provides
    fun setGridColumns(repository: SettingsRepository) = SetGridColumnsUseCase(repository)
}
