package com.rodrigoleao.meuslocais.domain.maps

import java.net.URLDecoder

/** Uma URL decomposta à mão (java.net.URI rejeita caracteres que o Maps usa, como `|`). */
internal data class UrlParts(
    val host: String,
    val path: String,
    val query: Map<String, String>,
)

/**
 * Reconhecimento de links do Google Maps: extrai a URL de um texto colado, diz se o host é do Maps
 * e se o link é encurtado (precisa ser expandido antes de ser interpretado).
 */
object MapsUrls {

    private val SHORT_HOSTS = setOf("maps.app.goo.gl", "goo.gl")

    /** google.com, google.com.br, google.co.uk, maps.google.com... e qualquer subdomínio deles. */
    private val GOOGLE_HOST = Regex("""^(?:[a-z0-9-]+\.)*google\.(?:com|[a-z]{2,3}|com?\.[a-z]{2})$""")

    private val URL_PARTS = Regex("""^https?://([^/?#]+)([^?#]*)(?:\?([^#]*))?(?:#.*)?$""", RegexOption.IGNORE_CASE)

    /** Prefixos aceitos quando o usuário cola o link sem o `https://`. */
    private val SCHEMELESS_PREFIXES = listOf("maps.app.goo.gl/", "goo.gl/maps", "maps.google.", "www.google.", "google.")

    /**
     * Extrai a URL de um texto colado. O compartilhamento do Maps costuma vir como
     * "Nome do lugar\nhttps://maps.app.goo.gl/abc", então procura a URL no meio do texto e
     * dá preferência à primeira que seja do Maps.
     */
    fun extractUrl(raw: String): String? {
        val candidates = raw.trim()
            .split(Regex("""\s+"""))
            .mapNotNull { token ->
                val t = token.trimEnd('.', ',', ';')
                when {
                    t.startsWith("http://", ignoreCase = true) || t.startsWith("https://", ignoreCase = true) -> t
                    SCHEMELESS_PREFIXES.any { t.startsWith(it, ignoreCase = true) } -> "https://$t"
                    else -> null
                }
            }
        return candidates.firstOrNull { isMapsLink(it) } ?: candidates.firstOrNull()
    }

    /** `true` se a URL é do Google Maps (longa, encurtada ou embrulhada na página de consentimento). */
    fun isMapsLink(url: String): Boolean {
        val parts = parse(unwrapConsent(url)) ?: return false
        return isShort(parts) || isLong(parts)
    }

    /** `true` se a URL é encurtada e precisa ser expandida (ex.: `maps.app.goo.gl/abc`). */
    fun isShortLink(url: String): Boolean {
        val parts = parse(unwrapConsent(url)) ?: return false
        return isShort(parts)
    }

    /**
     * Na Europa, o Google pode redirecionar para `consent.google.com/...?continue=<url do maps>`.
     * Devolve a URL embrulhada; para qualquer outra URL, devolve a própria.
     */
    fun unwrapConsent(url: String): String {
        var current = url
        repeat(2) {
            val parts = parse(current) ?: return current
            if (!parts.host.startsWith("consent.") || !GOOGLE_HOST.matches(parts.host)) return current
            current = parts.query["continue"]?.takeIf { it.isNotBlank() } ?: return current
        }
        return current
    }

    internal fun parse(url: String): UrlParts? {
        val m = URL_PARTS.matchEntire(url.trim()) ?: return null
        val host = m.groupValues[1].substringAfterLast('@').substringBefore(':').lowercase()
        val path = m.groupValues[2]
        val query = m.groupValues[3]
            .split('&')
            .filter { it.isNotEmpty() }
            .associate { pair ->
                val key = pair.substringBefore('=')
                val value = pair.substringAfter('=', "")
                decode(key) to decode(value)
            }
        return UrlParts(host, path, query)
    }

    internal fun isShort(parts: UrlParts): Boolean = when (parts.host) {
        "maps.app.goo.gl" -> true
        "goo.gl" -> parts.path.startsWith("/maps")
        else -> false
    }

    internal fun isLong(parts: UrlParts): Boolean {
        if (parts.host in SHORT_HOSTS || !GOOGLE_HOST.matches(parts.host)) return false
        return parts.host.startsWith("maps.") || parts.path == "/maps" || parts.path.startsWith("/maps/")
    }

    /** Decodifica %XX e `+` (espaço); se a sequência for inválida, devolve o texto como veio. */
    internal fun decode(value: String): String =
        try {
            URLDecoder.decode(value, "UTF-8")
        } catch (ignored: IllegalArgumentException) {
            value
        }
}
