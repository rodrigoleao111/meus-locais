package com.rodrigoleao.meuslocais.feature.common

import androidx.compose.runtime.Immutable
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase

/**
 * Visão de um [Location] para a grade. A URL da rota já vem pronta: assim o clique no card não
 * calcula nada e a UI não precisa conhecer o formato do link do Google Maps.
 *
 * @property routeUrl `null` quando o local não tem destino utilizável (nunca abrimos uma rota errada).
 */
@Immutable
data class LocationUi(
    val id: Long,
    val name: String,
    val iconId: String,
    val isFavorite: Boolean,
    val routeUrl: String?,
)

fun Location.toUi(buildDirectionsUrl: BuildDirectionsUrlUseCase): LocationUi = LocationUi(
    id = id,
    name = name,
    iconId = iconId,
    isFavorite = isFavorite,
    routeUrl = buildDirectionsUrl(this),
)
