package com.rodrigoleao.meuslocais.data.mapper

import com.rodrigoleao.meuslocais.data.local.LocationEntity
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode

fun LocationEntity.toDomain(): Location = Location(
    id = id,
    name = name,
    mapsUrl = mapsUrl,
    destination = destination,
    latitude = latitude,
    longitude = longitude,
    iconId = iconId,
    isFavorite = isFavorite,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
    travelMode = TravelMode.fromId(travelMode),
)

fun Location.toEntity(): LocationEntity = LocationEntity(
    id = id,
    name = name,
    mapsUrl = mapsUrl,
    destination = destination,
    latitude = latitude,
    longitude = longitude,
    iconId = iconId,
    isFavorite = isFavorite,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
    travelMode = travelMode.id,
)
