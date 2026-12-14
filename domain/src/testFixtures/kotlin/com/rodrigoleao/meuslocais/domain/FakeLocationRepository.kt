package com.rodrigoleao.meuslocais.domain

import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Repositório em memória que imita o comportamento do Room (ordem, id gerado, favoritos). */
class FakeLocationRepository(initial: List<Location> = emptyList()) : LocationRepository {

    private val items = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    val current: List<Location> get() = items.value.sortedBy { it.sortOrder }

    override fun observeAll(): Flow<List<Location>> = items.map { list -> list.sortedBy { it.sortOrder } }

    override fun observeFavorites(): Flow<List<Location>> =
        observeAll().map { list -> list.filter { it.isFavorite } }

    override fun observeById(id: Long): Flow<Location?> = items.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: Long): Location? = items.value.firstOrNull { it.id == id }

    override suspend fun add(location: Location): Long {
        val id = nextId++
        val order = (items.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
        items.value = items.value + location.copy(id = id, sortOrder = order)
        return id
    }

    override suspend fun update(location: Location) {
        items.value = items.value.map { if (it.id == location.id) location else it }
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        items.value = items.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }

    override suspend fun reorder(orderedIds: List<Long>) {
        items.value = items.value.map { loc ->
            val index = orderedIds.indexOf(loc.id)
            if (index >= 0) loc.copy(sortOrder = index) else loc
        }
    }
}

fun location(
    id: Long = 0,
    name: String = "Casa",
    mapsUrl: String = "https://www.google.com/maps/place/Casa/@-23.5,-46.6,17z",
    destination: String? = "Casa",
    latitude: Double? = -23.5,
    longitude: Double? = -46.6,
    iconId: String = "home",
    isFavorite: Boolean = false,
    sortOrder: Int = 0,
    createdAt: Long = 1_000,
    updatedAt: Long = 1_000,
    travelMode: TravelMode = TravelMode.DEFAULT,
) = Location(
    id, name, mapsUrl, destination, latitude, longitude, iconId, isFavorite, sortOrder, createdAt, updatedAt, travelMode,
)
