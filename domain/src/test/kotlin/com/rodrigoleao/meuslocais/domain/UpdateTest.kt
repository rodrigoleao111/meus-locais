package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.model.AppVersion
import com.rodrigoleao.meuslocais.domain.usecase.CheckForUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.DownloadUpdateUseCase
import com.rodrigoleao.meuslocais.domain.usecase.UpdateCheckResult
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UpdateTest {

    // --- AppVersion ---

    @Test
    fun `le o numero do versionName e da etiqueta da release`() {
        assertThat(AppVersion.parse("1.1.0")).isEqualTo(AppVersion(1, 1, 0))
        assertThat(AppVersion.parse("v1.2.3")).isEqualTo(AppVersion(1, 2, 3))
        assertThat(AppVersion.parse("V2.0.1")).isEqualTo(AppVersion(2, 0, 1))
    }

    @Test
    fun `o que vem depois do numero e ignorado`() {
        assertThat(AppVersion.parse("1.1.0-debug")).isEqualTo(AppVersion(1, 1, 0))
        assertThat(AppVersion.parse("1.2.0-beta.1")).isEqualTo(AppVersion(1, 2, 0))
        assertThat(AppVersion.parse(" v1.2.0 ")).isEqualTo(AppVersion(1, 2, 0))
    }

    @Test
    fun `partes que faltam valem zero`() {
        assertThat(AppVersion.parse("2")).isEqualTo(AppVersion(2, 0, 0))
        assertThat(AppVersion.parse("v2.5")).isEqualTo(AppVersion(2, 5, 0))
    }

    @Test
    fun `texto sem numero no comeco nao e versao`() {
        listOf("", "   ", "v", "latest", "release-1.2.0", "-1.0.0", ".5").forEach { raw ->
            assertThat(AppVersion.parse(raw)).isNull()
        }
    }

    @Test
    fun `numero grande demais nao e versao`() {
        assertThat(AppVersion.parse("999999999.1.0")).isEqualTo(AppVersion(999_999_999, 1, 0))
        assertThat(AppVersion.parse("1000000000.1.0")).isNull()
    }

    @Test
    fun `a comparacao e numerica e nao de texto`() {
        assertThat(AppVersion(1, 10, 0)).isGreaterThan(AppVersion(1, 9, 0))
        assertThat(AppVersion(1, 1, 10)).isGreaterThan(AppVersion(1, 1, 9))
        assertThat(AppVersion(2, 0, 0)).isGreaterThan(AppVersion(1, 99, 99))
        assertThat(AppVersion(1, 1, 0)).isEquivalentAccordingToCompareTo(AppVersion(1, 1, 0))
    }

    @Test
    fun `a versao se escreve com tres numeros`() {
        assertThat(AppVersion(1, 2, 0).toString()).isEqualTo("1.2.0")
    }

    // --- CheckForUpdateUseCase ---

    private fun check(current: String, repository: FakeUpdateRepository) = CheckForUpdateUseCase(repository, current)

    @Test
    fun `release mais nova que a instalada esta disponivel`() = runTest {
        val release = appRelease("1.2.0")

        val result = check("1.1.0", FakeUpdateRepository(latest = release))()

        assertThat(result).isEqualTo(UpdateCheckResult.Available(release))
    }

    @Test
    fun `mesma versao ou mais nova que a release esta em dia`() = runTest {
        val repository = FakeUpdateRepository(latest = appRelease("1.1.0"))

        assertThat(check("1.1.0", repository)()).isEqualTo(UpdateCheckResult.UpToDate)
        assertThat(check("1.1.0-debug", repository)()).isEqualTo(UpdateCheckResult.UpToDate)
        assertThat(check("1.2.0", repository)()).isEqualTo(UpdateCheckResult.UpToDate)
    }

    @Test
    fun `sem saber a ultima release a verificacao falha`() = runTest {
        val result = check("1.1.0", FakeUpdateRepository(latest = null))()

        assertThat(result).isEqualTo(UpdateCheckResult.Failed)
    }

    @Test
    fun `versao instalada ilegivel falha sem consultar a rede`() = runTest {
        val repository = FakeUpdateRepository(latest = appRelease("1.2.0"))

        val result = check("sem-numero", repository)()

        assertThat(result).isEqualTo(UpdateCheckResult.Failed)
        assertThat(repository.checkCalls).isEqualTo(0)
    }

    // --- DownloadUpdateUseCase ---

    @Test
    fun `baixar devolve o arquivo e repassa o andamento`() = runTest {
        val apk = File("meus-locais-1.2.0.apk")
        val repository = FakeUpdateRepository(downloaded = apk)
        repository.progress = listOf(100L to 1_000L, 1_000L to 1_000L)
        val seen = mutableListOf<Pair<Long, Long>>()

        val result = DownloadUpdateUseCase(repository)(appRelease()) { done, total -> seen += done to total }

        assertThat(result).isEqualTo(apk)
        assertThat(seen).containsExactly(100L to 1_000L, 1_000L to 1_000L).inOrder()
    }

    @Test
    fun `download que falha devolve nulo`() = runTest {
        val result = DownloadUpdateUseCase(FakeUpdateRepository(downloaded = null))(appRelease()) { _, _ -> }

        assertThat(result).isNull()
    }
}
