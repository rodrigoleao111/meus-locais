package com.rodrigoleao.meuslocais.data.network

import com.rodrigoleao.meuslocais.domain.maps.MapsUrls
import com.rodrigoleao.meuslocais.domain.repository.MapsLinkResolver
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Expande links encurtados do Maps seguindo os redirecionamentos à mão, sem biblioteca de rede.
 *
 * Segurança: só se conecta a hosts de links encurtados do Maps (`maps.app.goo.gl`, `goo.gl/maps`).
 * Assim que um redirecionamento aponta para outro lugar (a URL longa do Maps), a corrente para e
 * essa URL é devolvida sem ser acessada.
 */
class HttpMapsLinkResolver : MapsLinkResolver {

    override suspend fun resolve(shortUrl: String): String? = withContext(Dispatchers.IO) {
        try {
            follow(shortUrl)
        } catch (error: IOException) {
            null
        } catch (error: IllegalArgumentException) {
            null
        }
    }

    private fun follow(start: String): String? {
        var current = start.replaceFirst("http://", "https://", ignoreCase = true)
        repeat(MAX_REDIRECTS) {
            current = MapsUrls.unwrapConsent(current)
            if (!MapsUrls.isShortLink(current)) return current
            current = nextLocation(current) ?: return null
        }
        return null
    }

    /** Faz um GET sem seguir redirecionamentos e devolve o destino do cabeçalho `Location`. */
    private fun nextLocation(url: String): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9")
            if (connection.responseCode !in 300..399) return null
            val location = connection.getHeaderField("Location") ?: return null
            // O destino pode ser relativo; resolve contra a URL atual.
            return URL(URL(url), location).toString()
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_REDIRECTS = 5
        const val TIMEOUT_MS = 8_000
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    }
}
