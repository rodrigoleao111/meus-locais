package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository
import java.text.Normalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Todos os locais, na ordem da grade, opcionalmente filtrados pelo nome. */
class GetLocationsUseCase(private val repository: LocationRepository) {
    operator fun invoke(query: String = ""): Flow<List<Location>> =
        repository.observeAll().map { it.filterByName(query) }
}

/** Apenas os favoritos, opcionalmente filtrados pelo nome. */
class GetFavoriteLocationsUseCase(private val repository: LocationRepository) {
    operator fun invoke(query: String = ""): Flow<List<Location>> =
        repository.observeFavorites().map { it.filterByName(query) }
}

/** Um local pelo id; emite `null` se não existir. */
class GetLocationByIdUseCase(private val repository: LocationRepository) {
    operator fun invoke(id: Long): Flow<Location?> = repository.observeById(id)
}

/** Busca pelo nome ignorando maiúsculas e acentos ("cafe" encontra "Café"). */
internal fun List<Location>.filterByName(query: String): List<Location> {
    val needle = query.normalizedForSearch()
    if (needle.isEmpty()) return this
    return filter { it.name.normalizedForSearch().contains(needle) }
}

private val DIACRITICS = Regex("""\p{M}+""")

internal fun String.normalizedForSearch(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase()
