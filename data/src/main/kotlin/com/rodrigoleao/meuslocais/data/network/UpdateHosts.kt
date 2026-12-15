package com.rodrigoleao.meuslocais.data.network

import java.net.MalformedURLException
import java.net.URL

/**
 * Os únicos endereços que a atualização acessa: a API do GitHub, a página de download da release e
 * o servidor de arquivos para onde o GitHub redireciona o download (que já mudou de nome antes,
 * por isso os dois). Só HTTPS, na porta padrão. Qualquer redirecionamento para outro lugar é recusado.
 */
internal object UpdateHosts {

    private val ALLOWED = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    fun isAllowed(url: String): Boolean = try {
        val parsed = URL(url)
        parsed.protocol == "https" && (parsed.port == -1 || parsed.port == 443) && parsed.host.lowercase() in ALLOWED
    } catch (_: MalformedURLException) {
        false
    }
}
