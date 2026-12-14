package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.model.Location
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLEncoder

/**
 * Monta a URL oficial de direções do Google Maps (Maps URLs):
 * `https://www.google.com/maps/dir/?api=1&destination=...&travelmode=driving`, com o modo de transporte
 * do próprio local (`driving`, `walking`, `transit` ou `bicycling`).
 *
 * O parâmetro `origin` é omitido de propósito: assim o próprio Maps usa a localização atual do
 * usuário, e o app não precisa de permissão de localização.
 */
class BuildDirectionsUrlUseCase {

    /** @return a URL, ou `null` se o local não tem destino utilizável. */
    operator fun invoke(location: Location): String? {
        val target = target(location) ?: return null
        return "$BASE_URL?api=1&destination=${encode(target)}&travelmode=${location.travelMode.id}"
    }

    /** Prefere as coordenadas (mais precisas); sem elas, usa o texto do destino. */
    private fun target(location: Location): String? {
        val lat = location.latitude
        val lng = location.longitude
        if (lat != null && lng != null) return "${plain(lat)},${plain(lng)}"
        return location.destination?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Sem notação científica (1.0E-4) nem zeros sobrando. */
    private fun plain(value: Double): String =
        BigDecimal(value).setScale(7, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private companion object {
        const val BASE_URL = "https://www.google.com/maps/dir/"
    }
}
