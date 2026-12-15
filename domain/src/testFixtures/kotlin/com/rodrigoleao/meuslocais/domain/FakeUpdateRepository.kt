package com.rodrigoleao.meuslocais.domain

import com.rodrigoleao.meuslocais.domain.model.AppRelease
import com.rodrigoleao.meuslocais.domain.model.AppVersion
import com.rodrigoleao.meuslocais.domain.repository.UpdateRepository
import java.io.File
import kotlinx.coroutines.CompletableDeferred

/** Uma release de teste; o endereço do APK é inventado. */
fun appRelease(version: String = "1.2.0", sizeBytes: Long = 1_500_000, sha256: String? = null) = AppRelease(
    version = checkNotNull(AppVersion.parse(version)),
    apkUrl = "https://github.com/exemplo/meus-locais/releases/download/v$version/meus-locais-$version.apk",
    sizeBytes = sizeBytes,
    sha256 = sha256,
)

/**
 * Fonte de atualizações em memória. Os dois portões deixam o teste ver o estado "em andamento" e
 * cancelar: enquanto o portão está definido e fechado, a chamada correspondente não termina.
 */
class FakeUpdateRepository(
    var latest: AppRelease? = null,
    var downloaded: File? = null,
) : UpdateRepository {

    var checkCalls = 0
        private set
    var downloadCalls = 0
        private set

    var checkGate: CompletableDeferred<Unit>? = null
    var downloadGate: CompletableDeferred<Unit>? = null

    /** Andamento (baixados, total) que o download informa antes de terminar. */
    var progress: List<Pair<Long, Long>> = emptyList()

    override suspend fun latestRelease(): AppRelease? {
        checkCalls++
        checkGate?.await()
        return latest
    }

    override suspend fun download(release: AppRelease, onProgress: (downloaded: Long, total: Long) -> Unit): File? {
        downloadCalls++
        progress.forEach { (done, total) -> onProgress(done, total) }
        downloadGate?.await()
        return downloaded
    }
}
