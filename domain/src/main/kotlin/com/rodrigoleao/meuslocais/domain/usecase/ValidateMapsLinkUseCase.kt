package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.maps.MapsLink
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkParser
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkResult
import com.rodrigoleao.meuslocais.domain.maps.MapsUrls
import com.rodrigoleao.meuslocais.domain.repository.MapsLinkResolver

/**
 * Valida o que o usuário colou e identifica o destino.
 *
 * Links longos são interpretados localmente (sem internet). Links encurtados passam antes pelo
 * [MapsLinkResolver]. Se o destino não puder ser identificado com segurança, recusa o link em vez
 * de arriscar abrir uma rota errada.
 */
class ValidateMapsLinkUseCase(private val resolver: MapsLinkResolver) {

    suspend operator fun invoke(raw: String): MapsLinkResult {
        if (raw.isBlank()) return MapsLinkResult.Invalid(MapsLinkError.EMPTY)

        val url = MapsUrls.extractUrl(raw)
        if (url == null || !MapsUrls.isMapsLink(url)) return MapsLinkResult.Invalid(MapsLinkError.NOT_MAPS_LINK)

        val longUrl = if (MapsUrls.isShortLink(url)) {
            resolver.resolve(url) ?: return MapsLinkResult.Invalid(MapsLinkError.SHORT_LINK_UNRESOLVED)
        } else {
            url
        }

        val parsed = MapsLinkParser.parse(longUrl)
            ?: return MapsLinkResult.Invalid(MapsLinkError.DESTINATION_NOT_FOUND)

        return MapsLinkResult.Valid(
            MapsLink(
                originalUrl = url,
                destination = parsed.destination,
                latitude = parsed.latitude,
                longitude = parsed.longitude,
            ),
        )
    }

    /** Checagem rápida de formato, sem rede: serve para dar retorno imediato enquanto o usuário digita. */
    fun looksLikeMapsLink(raw: String): Boolean = MapsUrls.extractUrl(raw)?.let(MapsUrls::isMapsLink) == true
}
