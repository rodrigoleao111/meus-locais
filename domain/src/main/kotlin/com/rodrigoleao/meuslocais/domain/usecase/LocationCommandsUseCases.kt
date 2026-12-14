package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.repository.LocationRepository

class DeleteLocationUseCase(private val repository: LocationRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}

class ToggleFavoriteUseCase(private val repository: LocationRepository) {
    /** Inverte o estado de favorito do local. Não faz nada se ele não existir mais. */
    suspend operator fun invoke(id: Long) {
        val location = repository.getById(id) ?: return
        repository.setFavorite(id, !location.isFavorite)
    }
}

class ReorderLocationsUseCase(private val repository: LocationRepository) {
    /** @param orderedIds os ids na nova ordem da grade (o primeiro vira a primeira posição). */
    suspend operator fun invoke(orderedIds: List<Long>) {
        if (orderedIds.isNotEmpty()) repository.reorder(orderedIds)
    }
}
