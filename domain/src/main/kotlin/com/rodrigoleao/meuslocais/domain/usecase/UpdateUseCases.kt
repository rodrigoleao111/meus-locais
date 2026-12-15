package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.model.AppRelease
import com.rodrigoleao.meuslocais.domain.model.AppVersion
import com.rodrigoleao.meuslocais.domain.repository.UpdateRepository
import java.io.File

sealed interface UpdateCheckResult {
    /** A versão instalada é a mais recente (ou mais nova que a última release). */
    data object UpToDate : UpdateCheckResult

    data class Available(val release: AppRelease) : UpdateCheckResult

    /** Não deu para saber: sem internet ou resposta inesperada do GitHub. */
    data object Failed : UpdateCheckResult
}

/** Compara a versão instalada ([currentVersionName], o `versionName` do app) com a última release. */
class CheckForUpdateUseCase(
    private val repository: UpdateRepository,
    private val currentVersionName: String,
) {
    suspend operator fun invoke(): UpdateCheckResult {
        val current = AppVersion.parse(currentVersionName) ?: return UpdateCheckResult.Failed
        val latest = repository.latestRelease() ?: return UpdateCheckResult.Failed
        return if (latest.version > current) UpdateCheckResult.Available(latest) else UpdateCheckResult.UpToDate
    }
}

class DownloadUpdateUseCase(private val repository: UpdateRepository) {
    suspend operator fun invoke(release: AppRelease, onProgress: (downloaded: Long, total: Long) -> Unit): File? =
        repository.download(release, onProgress)
}
