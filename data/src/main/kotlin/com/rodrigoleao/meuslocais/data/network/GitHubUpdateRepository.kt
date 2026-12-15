package com.rodrigoleao.meuslocais.data.network

import com.rodrigoleao.meuslocais.domain.model.AppRelease
import com.rodrigoleao.meuslocais.domain.repository.UpdateRepository
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Consulta e baixa as releases do app publicadas no GitHub, sem biblioteca de rede.
 *
 * Segurança: cada endereço acessado, inclusive os dos redirecionamentos, tem de passar por
 * [UpdateHosts]. O APK só é entregue se o tamanho e o SHA-256 que a release informa batem com o
 * que chegou; fora isso o Android ainda recusa uma atualização assinada por outra chave.
 *
 * @param downloadDir pasta dentro do cache do app onde o APK é guardado (uma versão por vez).
 */
class GitHubUpdateRepository(private val downloadDir: File) : UpdateRepository {

    override suspend fun latestRelease(): AppRelease? = withContext(Dispatchers.IO) {
        try {
            val body = open(LATEST_RELEASE_URL, ACCEPT_JSON) { it.inputStream.bufferedReader().use { reader -> reader.readText() } }
            body?.let(GitHubReleaseParser::parse)
        } catch (_: IOException) {
            null
        }
    }

    override suspend fun download(release: AppRelease, onProgress: (downloaded: Long, total: Long) -> Unit): File? =
        withContext(Dispatchers.IO) {
            val job = currentCoroutineContext()[Job]
            downloadDir.mkdirs()
            // Uma versão por vez: o que sobrou de um download anterior não serve mais.
            downloadDir.listFiles()?.forEach { it.delete() }
            val target = File(downloadDir, "meus-locais-${release.version}.apk")
            val partial = File(downloadDir, "${target.name}.part")
            try {
                val copy = open(release.apkUrl, ACCEPT_APK) { connection ->
                    val total = connection.contentLengthLong.takeIf { it > 0 } ?: release.sizeBytes
                    partial.outputStream().buffered().use { out ->
                        Sha256Copy.copy(connection.inputStream, out, total, onProgress) { job?.ensureActive() }
                    }
                } ?: return@withContext null
                val sizeMatches = release.sizeBytes <= 0 || copy.bytes == release.sizeBytes
                val hashMatches = release.sha256 == null || copy.sha256 == release.sha256
                if (sizeMatches && hashMatches && partial.renameTo(target)) target else null
            } catch (_: IOException) {
                null
            } finally {
                // Cancelado, falho ou já renomeado: o arquivo parcial nunca fica para trás.
                partial.delete()
            }
        }

    /**
     * Faz um GET seguindo os redirecionamentos à mão (até [MAX_REDIRECTS]) e entrega a conexão com
     * resposta 200 a [read]. Devolve `null` se algum endereço da corrente não é permitido, se a
     * resposta não é 200 ou se há redirecionamentos demais.
     */
    private fun <T> open(startUrl: String, accept: String, read: (HttpURLConnection) -> T): T? {
        var url = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateHosts.isAllowed(url)) return null
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Accept", accept)
                when (connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> return read(connection)
                    in REDIRECTS -> {
                        val location = connection.getHeaderField("Location") ?: return null
                        // O destino pode ser relativo; resolve contra a URL atual.
                        url = URL(URL(url), location).toString()
                    }
                    else -> return null
                }
            } finally {
                connection.disconnect()
            }
        }
        return null
    }

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/rodrigoleao111/meus-locais/releases/latest"
        const val ACCEPT_JSON = "application/vnd.github+json"
        const val ACCEPT_APK = "application/octet-stream"
        const val USER_AGENT = "MeusLocais-Updater"
        const val MAX_REDIRECTS = 5
        const val TIMEOUT_MS = 15_000
        val REDIRECTS = setOf(301, 302, 303, 307, 308)
    }
}
