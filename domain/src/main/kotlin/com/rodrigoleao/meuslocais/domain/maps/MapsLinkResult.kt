package com.rodrigoleao.meuslocais.domain.maps

/** Um link do Maps aceito: o original preservado e o destino já normalizado. */
data class MapsLink(
    /** URL como o usuário colou (pode ser encurtada). É o que fica salvo em `Location.mapsUrl`. */
    val originalUrl: String,
    val destination: String,
    val latitude: Double?,
    val longitude: Double?,
)

enum class MapsLinkError {
    /** Campo vazio. */
    EMPTY,

    /** O texto não contém um link do Google Maps. */
    NOT_MAPS_LINK,

    /** É um link do Maps, mas não identifica um lugar (ex.: só uma região do mapa). */
    DESTINATION_NOT_FOUND,

    /** Link encurtado que não pôde ser expandido (sem internet, expirado ou bloqueado). */
    SHORT_LINK_UNRESOLVED,
}

sealed interface MapsLinkResult {
    data class Valid(val link: MapsLink) : MapsLinkResult
    data class Invalid(val error: MapsLinkError) : MapsLinkResult
}
