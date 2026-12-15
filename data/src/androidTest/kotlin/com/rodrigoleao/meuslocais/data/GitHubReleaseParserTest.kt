package com.rodrigoleao.meuslocais.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.data.network.GitHubReleaseParser
import com.rodrigoleao.meuslocais.domain.model.AppVersion
import org.junit.Test
import org.junit.runner.RunWith

/** Roda no aparelho porque o `org.json` de verdade só existe no Android (na JVM ele é um esqueleto vazio). */
@RunWith(AndroidJUnit4::class)
class GitHubReleaseParserTest {

    private val hash = "765b3af965a2d142374b5bb2c0855c59b8d712072a7acee6fd07b724917b1897"
    private val url = "https://github.com/dono/app/releases/download/v1.2.0/meus-locais-1.2.0.apk"

    private fun release(tag: String = "v1.2.0", assets: String) =
        """{"tag_name":"$tag","name":"Meus Locais","draft":false,"prerelease":false,"assets":[$assets]}"""

    private fun apk(name: String = "meus-locais-1.2.0.apk", digest: String = "\"sha256:$hash\"", size: String = "1567998") =
        """{"name":"$name","size":$size,"digest":$digest,"browser_download_url":"https://github.com/dono/app/releases/download/v1.2.0/$name"}"""

    @Test
    fun leAVersaoOApkOTamanhoEOResumo() {
        val parsed = GitHubReleaseParser.parse(release(assets = apk()))!!

        assertThat(parsed.version).isEqualTo(AppVersion(1, 2, 0))
        assertThat(parsed.apkUrl).isEqualTo(url)
        assertThat(parsed.sizeBytes).isEqualTo(1_567_998L)
        assertThat(parsed.sha256).isEqualTo(hash)
    }

    @Test
    fun oResumoEmMaiusculasVoltaEmMinusculas() {
        val parsed = GitHubReleaseParser.parse(release(assets = apk(digest = "\"SHA256:${hash.uppercase()}\"")))!!

        assertThat(parsed.sha256).isEqualTo(hash)
    }

    @Test
    fun semResumoUsavelAReleaseAindaVale() {
        listOf("null", "\"\"", "\"sha512:abcdef\"", "\"sha256:abc123\"", "\"$hash\"").forEach { digest ->
            val parsed = GitHubReleaseParser.parse(release(assets = apk(digest = digest)))!!

            assertThat(parsed.sha256).isNull()
            assertThat(parsed.apkUrl).isEqualTo(url)
        }
    }

    @Test
    fun semTamanhoOTamanhoEZero() {
        val parsed = GitHubReleaseParser.parse(
            release(assets = """{"name":"app.apk","browser_download_url":"$url"}"""),
        )!!

        assertThat(parsed.sizeBytes).isEqualTo(0L)
    }

    @Test
    fun pulaOQueNaoEApkEPegaOPrimeiroApk() {
        val notes = """{"name":"notas.txt","size":10,"browser_download_url":"https://github.com/dono/app/releases/download/v1.2.0/notas.txt"}"""
        val parsed = GitHubReleaseParser.parse(release(assets = "$notes,${apk(name = "primeiro.APK")},${apk(name = "segundo.apk")}"))!!

        assertThat(parsed.apkUrl).endsWith("/primeiro.APK")
    }

    @Test
    fun anexoSemEnderecoDeDownloadNaoServe() {
        val broken = """{"name":"app.apk","size":10}"""

        assertThat(GitHubReleaseParser.parse(release(assets = broken))).isNull()
        assertThat(GitHubReleaseParser.parse(release(assets = "$broken,${apk()}"))!!.apkUrl).isEqualTo(url)
    }

    @Test
    fun semApkOuSemAnexosNaoHaAtualizacao() {
        val notes = """{"name":"notas.txt","size":10,"browser_download_url":"https://github.com/dono/app/releases/download/v1.2.0/notas.txt"}"""

        assertThat(GitHubReleaseParser.parse(release(assets = notes))).isNull()
        assertThat(GitHubReleaseParser.parse(release(assets = ""))).isNull()
        assertThat(GitHubReleaseParser.parse("""{"tag_name":"v1.2.0"}""")).isNull()
    }

    @Test
    fun etiquetaSemNumeroNaoEVersao() {
        assertThat(GitHubReleaseParser.parse(release(tag = "latest", assets = apk()))).isNull()
        assertThat(GitHubReleaseParser.parse(release(tag = "", assets = apk()))).isNull()
        assertThat(GitHubReleaseParser.parse("""{"assets":[${apk()}]}""")).isNull()
    }

    @Test
    fun respostaQueNaoEUmObjetoJsonNaoQuebra() {
        listOf("", "   ", "nao e json", "[]", "null", "{", """{"message":"Not Found"}""").forEach { body ->
            assertThat(GitHubReleaseParser.parse(body)).isNull()
        }
    }
}
