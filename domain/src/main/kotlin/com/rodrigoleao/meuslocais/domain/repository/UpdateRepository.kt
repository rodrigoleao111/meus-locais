package com.rodrigoleao.meuslocais.domain.repository

import com.rodrigoleao.meuslocais.domain.model.AppRelease
import java.io.File

/**
 * Fonte das atualizações do app: as releases publicadas no GitHub. Só é usada quando o usuário
 * toca em "Verificar atualizações"; o app nunca consulta a rede por conta própria.
 */
interface UpdateRepository {

    /** @return a release mais recente, ou `null` se não foi possível saber (sem internet, resposta inesperada). */
    suspend fun latestRelease(): AppRelease?

    /**
     * Baixa o APK de [release] e confere o tamanho e o SHA-256 que a release informa.
     *
     * [onProgress] recebe os bytes já baixados e o total (0 se o servidor não informar).
     *
     * @return o arquivo baixado e conferido, ou `null` se falhou. Nunca deixa um arquivo pela metade.
     */
    suspend fun download(release: AppRelease, onProgress: (downloaded: Long, total: Long) -> Unit): File?
}
