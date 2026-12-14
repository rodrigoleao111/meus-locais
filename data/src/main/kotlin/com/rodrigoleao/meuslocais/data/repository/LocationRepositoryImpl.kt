package com.rodrigoleao.meuslocais.data.repository

import com.rodrigoleao.meuslocais.data.local.LocationDao
import com.rodrigoleao.meuslocais.data.mapper.toDomain
import com.rodrigoleao.meuslocais.data.mapper.toEntity
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementação offline-first: tudo vem e vai para o Room; os Flows reemitem a cada alteração. */
class LocationRepositoryImpl(private val dao: LocationDao) : LocationRepository {

    override fun observeAll(): Flow<List<Location>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeFavorites(): Flow<List<Location>> =
        dao.observeFavorites().map { list -> list.map { it.toDomain() } }

    override fun observeById(id: Long): Flow<Location?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun getById(id: Long): Location? = dao.getById(id)?.toDomain()

    override suspend fun add(location: Location): Long = dao.insertAtEnd(location.toEntity())

    override suspend fun update(location: Location) = dao.update(location.toEntity())

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    override suspend fun reorder(orderedIds: List<Long>) = dao.reorder(orderedIds)
}
