package com.rodrigoleao.meuslocais.domain.model

/**
 * Um destino salvo pelo usuário.
 *
 * @property mapsUrl link original colado pelo usuário (preservado como veio, mesmo que encurtado).
 * @property destination destino normalizado usado para montar a rota: texto do endereço/lugar ou "lat,lng".
 * @property latitude latitude do destino, quando o link permitiu identificá-la.
 * @property longitude longitude do destino, quando o link permitiu identificá-la.
 * @property iconId identificador do ícone pixel art (o desenho em si é responsabilidade da UI).
 * @property sortOrder posição na grade; menor aparece primeiro.
 * @property travelMode como ir até o local; a rota abre no Google Maps nesse modo.
 */
data class Location(
    val id: Long = 0,
    val name: String,
    val mapsUrl: String,
    val destination: String?,
    val latitude: Double?,
    val longitude: Double?,
    val iconId: String,
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val travelMode: TravelMode = TravelMode.DEFAULT,
) {
    companion object {
        /** Tamanho máximo do nome, para manter os cards da grade organizados. */
        const val NAME_MAX_LENGTH = 24
        const val DEFAULT_ICON_ID = "other"
    }
}
