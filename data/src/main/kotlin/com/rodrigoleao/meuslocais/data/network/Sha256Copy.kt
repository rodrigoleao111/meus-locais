package com.rodrigoleao.meuslocais.data.network

import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/** O que foi copiado: quantos bytes e o SHA-256 deles em hexadecimal minúsculo. */
internal data class CopyResult(val bytes: Long, val sha256: String)

internal object Sha256Copy {

    private const val BUFFER_SIZE = 16 * 1024

    /**
     * Copia [input] para [output] calculando o SHA-256 no caminho, sem guardar o arquivo na memória.
     *
     * [onProgress] recebe os bytes copiados até agora e [total]. [checkActive] roda antes de cada
     * leitura: quem chama o usa para interromper a cópia (lançando uma exceção) quando é cancelada.
     */
    fun copy(
        input: InputStream,
        output: OutputStream,
        total: Long,
        onProgress: (copied: Long, total: Long) -> Unit,
        checkActive: () -> Unit = {},
    ): CopyResult {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        var copied = 0L
        while (true) {
            checkActive()
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
            output.write(buffer, 0, read)
            copied += read
            onProgress(copied, total)
        }
        return CopyResult(copied, digest.digest().joinToString("") { "%02x".format(it) })
    }
}
