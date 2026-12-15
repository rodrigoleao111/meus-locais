package com.rodrigoleao.meuslocais.data.network

import com.rodrigoleao.meuslocais.domain.model.AppRelease
import com.rodrigoleao.meuslocais.domain.model.AppVersion
import org.json.JSONException
import org.json.JSONObject

/**
 * Lê a resposta de `GET /repos/{dono}/{repo}/releases/latest` da API do GitHub: a etiqueta vira a
 * versão e o primeiro arquivo `.apk` anexado vira o download, com o tamanho e o `digest` (`sha256:...`)
 * que o GitHub calcula para cada anexo.
 */
internal object GitHubReleaseParser {

    private const val DIGEST_PREFIX = "sha256:"
    private val SHA256 = Regex("[0-9a-f]{64}")

    /** @return a release, ou `null` se a resposta não é JSON, não tem versão legível ou não tem APK. */
    fun parse(json: String): AppRelease? {
        try {
            val root = JSONObject(json)
            val version = AppVersion.parse(root.optString("tag_name")) ?: return null
            val assets = root.optJSONArray("assets") ?: return null
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val url = asset.optString("browser_download_url")
                if (url.isEmpty() || !asset.optString("name").endsWith(".apk", ignoreCase = true)) continue
                return AppRelease(
                    version = version,
                    apkUrl = url,
                    sizeBytes = asset.optLong("size", 0),
                    sha256 = sha256Of(asset.optString("digest")),
                )
            }
            return null
        } catch (_: JSONException) {
            return null
        }
    }

    private fun sha256Of(digest: String): String? {
        val lower = digest.lowercase()
        if (!lower.startsWith(DIGEST_PREFIX)) return null
        return lower.removePrefix(DIGEST_PREFIX).takeIf(SHA256::matches)
    }
}
