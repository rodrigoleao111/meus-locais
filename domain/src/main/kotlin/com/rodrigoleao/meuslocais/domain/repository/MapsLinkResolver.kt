package com.rodrigoleao.meuslocais.domain.repository

/**
 * Expande links encurtados do Google Maps (ex.: `maps.app.goo.gl/...`) seguindo os redirecionamentos.
 * É o único ponto do app que precisa de internet, e só é usado ao cadastrar/editar um link encurtado.
 */
interface MapsLinkResolver {
    /**
     * @return a URL longa final, ou `null` se não foi possível resolver (sem internet, link expirado, etc.).
     */
    suspend fun resolve(shortUrl: String): String?
}
