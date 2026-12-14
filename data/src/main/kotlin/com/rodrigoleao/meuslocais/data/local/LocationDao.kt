package com.rodrigoleao.meuslocais.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class LocationDao {

    @Query("SELECT * FROM locations ORDER BY sortOrder ASC, id ASC")
    abstract fun observeAll(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE isFavorite = 1 ORDER BY sortOrder ASC, id ASC")
    abstract fun observeFavorites(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE id = :id")
    abstract fun observeById(id: Long): Flow<LocationEntity?>

    @Query("SELECT * FROM locations WHERE id = :id")
    abstract suspend fun getById(id: Long): LocationEntity?

    @Insert
    abstract suspend fun insert(entity: LocationEntity): Long

    @Update
    abstract suspend fun update(entity: LocationEntity)

    @Query("DELETE FROM locations WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("UPDATE locations SET isFavorite = :favorite WHERE id = :id")
    abstract suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM locations")
    protected abstract suspend fun nextSortOrder(): Int

    @Query("UPDATE locations SET sortOrder = :sortOrder WHERE id = :id")
    protected abstract suspend fun setSortOrder(id: Long, sortOrder: Int)

    /** Insere no fim da ordem. Ler o próximo `sortOrder` e inserir acontecem na mesma transação. */
    @Transaction
    open suspend fun insertAtEnd(entity: LocationEntity): Long =
        insert(entity.copy(id = 0, sortOrder = nextSortOrder()))

    /** Regrava a posição de cada id conforme a ordem da lista, de forma atômica. */
    @Transaction
    open suspend fun reorder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> setSortOrder(id, index) }
    }
}
