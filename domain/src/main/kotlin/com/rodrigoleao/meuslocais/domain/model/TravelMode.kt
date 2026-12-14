package com.rodrigoleao.meuslocais.domain.model

/**
 * Como o usuário vai até um local. O [id] é exatamente o valor que o parâmetro `travelmode` da URL de
 * direções do Google Maps aceita, e é também o que o banco guarda: não o renomeie, porque os locais já
 * salvos seriam lidos como [DEFAULT].
 */
enum class TravelMode(val id: String) {
    DRIVING("driving"),
    WALKING("walking"),
    TRANSIT("transit"),
    BICYCLING("bicycling"),
    ;

    companion object {
        val DEFAULT = DRIVING

        /** `null` ou um valor que não existe (ex.: gravado por uma versão futura) volta ao padrão. */
        fun fromId(id: String?): TravelMode = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
