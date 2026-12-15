package com.rodrigoleao.meuslocais.data

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.data.network.CopyResult
import com.rodrigoleao.meuslocais.data.network.Sha256Copy
import com.rodrigoleao.meuslocais.data.network.UpdateHosts
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import org.junit.Assert.assertThrows
import org.junit.Test

class UpdateNetworkTest {

    // --- UpdateHosts ---

    @Test
    fun `aceita a API, a pagina de download e o servidor de arquivos do GitHub`() {
        listOf(
            "https://api.github.com/repos/dono/app/releases/latest",
            "https://github.com/dono/app/releases/download/v1.2.0/app-1.2.0.apk",
            "https://release-assets.githubusercontent.com/github-production-release-asset/1/2?sig=x",
            "https://objects.githubusercontent.com/github-production-release-asset-2e65be/1/2",
            "https://API.GitHub.com/repos/dono/app/releases/latest",
            "https://github.com:443/dono/app",
        ).forEach { assertThat(UpdateHosts.isAllowed(it)).isTrue() }
    }

    @Test
    fun `recusa http, outros hosts, portas diferentes e texto que nao e endereco`() {
        listOf(
            "http://api.github.com/repos/dono/app/releases/latest",
            "https://evil.example.com/app.apk",
            "https://github.com.evil.example.com/app.apk",
            "https://evilgithub.com/app.apk",
            "https://raw.githubusercontent.com/dono/app/main/app.apk",
            "https://github.com:8443/dono/app",
            "https://github.com@evil.example.com/app.apk",
            "ftp://github.com/app.apk",
            "file:///sdcard/app.apk",
            "github.com/dono/app",
            "",
        ).forEach { assertThat(UpdateHosts.isAllowed(it)).isFalse() }
    }

    // --- Sha256Copy ---

    private fun copy(
        bytes: ByteArray,
        total: Long = bytes.size.toLong(),
        onProgress: (Long, Long) -> Unit = { _, _ -> },
        checkActive: () -> Unit = {},
    ): Pair<ByteArrayOutputStream, CopyResult> {
        val output = ByteArrayOutputStream()
        return output to Sha256Copy.copy(ByteArrayInputStream(bytes), output, total, onProgress, checkActive)
    }

    @Test
    fun `o resumo de abc e o conhecido`() {
        val (_, result) = copy("abc".toByteArray())

        assertThat(result.sha256).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
        assertThat(result.bytes).isEqualTo(3L)
    }

    @Test
    fun `o resumo de um arquivo vazio e o conhecido`() {
        val (output, result) = copy(ByteArray(0))

        assertThat(result.sha256).isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
        assertThat(result.bytes).isEqualTo(0L)
        assertThat(output.size()).isEqualTo(0)
    }

    @Test
    fun `copia tudo e o resumo vale para varios blocos`() {
        val bytes = ByteArray(40_960) { (it * 31).toByte() }
        val expected = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        val (output, result) = copy(bytes)

        assertThat(output.toByteArray()).isEqualTo(bytes)
        assertThat(result.sha256).isEqualTo(expected)
        assertThat(result.bytes).isEqualTo(40_960L)
    }

    @Test
    fun `avisa o andamento a cada bloco com o total`() {
        val seen = mutableListOf<Pair<Long, Long>>()

        copy(ByteArray(40_960), total = 40_960, onProgress = { copied, total -> seen += copied to total })

        assertThat(seen).containsExactly(16_384L to 40_960L, 32_768L to 40_960L, 40_960L to 40_960L).inOrder()
    }

    @Test
    fun `a copia para quando quem chama manda interromper`() {
        var checks = 0

        assertThrows(IllegalStateException::class.java) {
            copy(ByteArray(40_960), checkActive = { if (++checks == 2) throw IllegalStateException("cancelado") })
        }
        assertThat(checks).isEqualTo(2)
    }
}
