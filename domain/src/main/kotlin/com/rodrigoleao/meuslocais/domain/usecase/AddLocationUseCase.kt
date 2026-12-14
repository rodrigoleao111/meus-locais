package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.maps.MapsLinkResult
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository

/** Valida nome e link e salva o novo local no fim da grade. */
class AddLocationUseCase(
    private val repository: LocationRepository,
    private val validateLink: ValidateMapsLinkUseCase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend operator fun invoke(
        name: String,
        link: String,
        iconId: String,
        travelMode: TravelMode = TravelMode.DEFAULT,
    ): SaveLocationResult {
        val cleanName = normalizeName(name)
        val nameError = validateName(cleanName)
        val linkResult = validateLink(link)

        if (nameError != null || linkResult !is MapsLinkResult.Valid) {
            return SaveLocationResult.Invalid(
                nameError = nameError,
                linkError = (linkResult as? MapsLinkResult.Invalid)?.error,
            )
        }

        val timestamp = now()
        val id = repository.add(
            Location(
                name = cleanName,
                mapsUrl = linkResult.link.originalUrl,
                destination = linkResult.link.destination,
                latitude = linkResult.link.latitude,
                longitude = linkResult.link.longitude,
                iconId = iconId.ifBlank { Location.DEFAULT_ICON_ID },
                createdAt = timestamp,
                updatedAt = timestamp,
                travelMode = travelMode,
            ),
        )
        return SaveLocationResult.Success(id)
    }
}

/** Remove espaços sobrando (inclusive os do meio) para o nome não quebrar o layout dos cards. */
internal fun normalizeName(name: String): String = name.trim().replace(Regex("""\s+"""), " ")

internal fun validateName(cleanName: String): NameError? = when {
    cleanName.isEmpty() -> NameError.EMPTY
    cleanName.length > Location.NAME_MAX_LENGTH -> NameError.TOO_LONG
    else -> null
}
