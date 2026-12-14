package com.rodrigoleao.meuslocais.domain.repository

import com.rodrigoleao.meuslocais.domain.model.Location
import kotlinx.coroutines.flow.Flow

/** Contrato de persistência dos locais. A implementação (Room) vive na camada Data. */
interface LocationRepository {

    /** Todos os locais, ordenados por [Location.sortOrder]. Emite de novo a cada alteração. */
    fun observeAll(): Flow<List<Location>>

    /** Apenas os favoritos, na mesma ordem da grade principal. */
    fun observeFavorites(): Flow<List<Location>>

    /** Um local específico; emite `null` se ele não existir (ou for excluído). */
    fun observeById(id: Long): Flow<Location?>

    suspend fun getById(id: Long): Location?

    /**
     * Salva um novo local no **fim** da ordem (o [Location.sortOrder] recebido é ignorado).
     * @return o id gerado localmente.
     */
    suspend fun add(location: Location): Long

    suspend fun update(location: Location)

    suspend fun delete(id: Long)

    suspend fun setFavorite(id: Long, favorite: Boolean)

    /** Grava a nova ordem: o primeiro id da lista passa a ser o primeiro da grade. */
    suspend fun reorder(orderedIds: List<Long>)
}
