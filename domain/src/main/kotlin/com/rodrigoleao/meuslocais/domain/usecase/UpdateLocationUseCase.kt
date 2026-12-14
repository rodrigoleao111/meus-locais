package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.maps.MapsLinkResult
import com.rodrigoleao.meuslocais.domain.maps.MapsUrls
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository

/**
 * Edita nome, link e ícone de um local existente.
 *
 * Se o link não mudou, o destino já salvo é reaproveitado: assim editar nome/ícone funciona
 * totalmente offline, mesmo para links que foram cadastrados encurtados.
 */
class UpdateLocationUseCase(
    private val repository: LocationRepository,
    private val validateLink: ValidateMapsLinkUseCase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(id: Long, name: String, link: String, iconId: String): SaveLocationResult {
        val current = repository.getById(id) ?: return SaveLocationResult.NotFound

        val cleanName = normalizeName(name)
        val nameError = validateName(cleanName)

        val linkUnchanged = MapsUrls.extractUrl(link) == current.mapsUrl
        val updated = if (linkUnchanged) {
            if (nameError != null) return SaveLocationResult.Invalid(nameError, null)
            current
        } else {
            val result = validateLink(link)
            if (nameError != null || result !is MapsLinkResult.Valid) {
                return SaveLocationResult.Invalid(nameError, (result as? MapsLinkResult.Invalid)?.error)
            }
            current.copy(
                mapsUrl = result.link.originalUrl,
                destination = result.link.destination,
                latitude = result.link.latitude,
                longitude = result.link.longitude,
            )
        }

        repository.update(
            updated.copy(
                name = cleanName,
                iconId = iconId.ifBlank { current.iconId },
                updatedAt = now(),
            ),
        )
        return SaveLocationResult.Success(id)
    }
}
