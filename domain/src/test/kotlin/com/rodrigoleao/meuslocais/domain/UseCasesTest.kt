package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkResult
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import com.rodrigoleao.meuslocais.domain.repository.MapsLinkResolver
import com.rodrigoleao.meuslocais.domain.usecase.AddLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetFavoriteLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.NameError
import com.rodrigoleao.meuslocais.domain.usecase.ReorderLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SaveLocationResult
import com.rodrigoleao.meuslocais.domain.usecase.ToggleFavoriteUseCase
import com.rodrigoleao.meuslocais.domain.usecase.UpdateLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ValidateMapsLinkUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

private const val LONG_LINK = "https://www.google.com/maps/place/Parque+Ibirapuera/@-23.58,-46.65,17z/data=!8m2!3d-23.5873788!4d-46.6573795"
private const val SHORT_LINK = "https://maps.app.goo.gl/AbCdEf123"

class ValidateMapsLinkUseCaseTest {
    private val resolver = mockk<MapsLinkResolver>()
    private val validate = ValidateMapsLinkUseCase(resolver)

    @Test
    fun `link longo valido e interpretado sem usar a rede`() = runTest {
        val result = validate(LONG_LINK) as MapsLinkResult.Valid

        assertThat(result.link.originalUrl).isEqualTo(LONG_LINK)
        assertThat(result.link.latitude).isEqualTo(-23.5873788)
        coVerify(exactly = 0) { resolver.resolve(any()) }
    }

    @Test
    fun `link encurtado e expandido e o original e preservado`() = runTest {
        coEvery { resolver.resolve(SHORT_LINK) } returns LONG_LINK

        val result = validate("Parque Ibirapuera\n$SHORT_LINK") as MapsLinkResult.Valid

        assertThat(result.link.originalUrl).isEqualTo(SHORT_LINK)
        assertThat(result.link.destination).isEqualTo("Parque Ibirapuera")
    }

    @Test
    fun `link encurtado que nao resolve vira erro especifico`() = runTest {
        coEvery { resolver.resolve(SHORT_LINK) } returns null

        assertThat(validate(SHORT_LINK)).isEqualTo(MapsLinkResult.Invalid(MapsLinkError.SHORT_LINK_UNRESOLVED))
    }

    @Test
    fun `link encurtado que expande para regiao do mapa e recusado`() = runTest {
        coEvery { resolver.resolve(SHORT_LINK) } returns "https://www.google.com/maps/@-23.5,-46.6,15z"

        assertThat(validate(SHORT_LINK)).isEqualTo(MapsLinkResult.Invalid(MapsLinkError.DESTINATION_NOT_FOUND))
    }

    @Test
    fun `vazio e link de outro site sao recusados`() = runTest {
        assertThat(validate("   ")).isEqualTo(MapsLinkResult.Invalid(MapsLinkError.EMPTY))
        assertThat(validate("https://example.com")).isEqualTo(MapsLinkResult.Invalid(MapsLinkError.NOT_MAPS_LINK))
        assertThat(validate("qualquer texto")).isEqualTo(MapsLinkResult.Invalid(MapsLinkError.NOT_MAPS_LINK))
    }
}

class AddLocationUseCaseTest {
    private val resolver = mockk<MapsLinkResolver>()
    private val repository = FakeLocationRepository()
    private val add = AddLocationUseCase(repository, ValidateMapsLinkUseCase(resolver), now = { 42L })

    @Test
    fun `salva o local normalizado no fim da ordem`() = runTest {
        add("Casa", LONG_LINK, "home")
        val result = add("  Casa   da  Vó ", LONG_LINK, "")

        assertThat(result).isInstanceOf(SaveLocationResult.Success::class.java)
        val saved = repository.current.last()
        assertThat(saved.name).isEqualTo("Casa da Vó")
        assertThat(saved.iconId).isEqualTo(Location.DEFAULT_ICON_ID)
        assertThat(saved.sortOrder).isEqualTo(1)
        assertThat(saved.createdAt).isEqualTo(42L)
        assertThat(saved.updatedAt).isEqualTo(42L)
        assertThat(saved.mapsUrl).isEqualTo(LONG_LINK)
        assertThat(saved.isFavorite).isFalse()
    }

    @Test
    fun `nome vazio ou longo demais nao salva`() = runTest {
        val empty = add("   ", LONG_LINK, "home") as SaveLocationResult.Invalid
        val tooLong = add("x".repeat(Location.NAME_MAX_LENGTH + 1), LONG_LINK, "home") as SaveLocationResult.Invalid

        assertThat(empty.nameError).isEqualTo(NameError.EMPTY)
        assertThat(empty.linkError).isNull()
        assertThat(tooLong.nameError).isEqualTo(NameError.TOO_LONG)
        assertThat(repository.current).isEmpty()
    }

    @Test
    fun `nome no limite exato e aceito`() = runTest {
        val result = add("x".repeat(Location.NAME_MAX_LENGTH), LONG_LINK, "home")

        assertThat(result).isInstanceOf(SaveLocationResult.Success::class.java)
    }

    @Test
    fun `reporta nome e link invalidos de uma vez`() = runTest {
        val result = add("", "https://example.com", "home") as SaveLocationResult.Invalid

        assertThat(result.nameError).isEqualTo(NameError.EMPTY)
        assertThat(result.linkError).isEqualTo(MapsLinkError.NOT_MAPS_LINK)
        assertThat(repository.current).isEmpty()
    }

    @Test
    fun `link encurtado e resolvido antes de salvar`() = runTest {
        coEvery { resolver.resolve(SHORT_LINK) } returns LONG_LINK

        add("Parque", SHORT_LINK, "park")

        val saved = repository.current.single()
        assertThat(saved.mapsUrl).isEqualTo(SHORT_LINK)
        assertThat(saved.latitude).isEqualTo(-23.5873788)
    }

    @Test
    fun `sem modo de transporte o local e salvo para ir de carro`() = runTest {
        add("Casa", LONG_LINK, "home")

        assertThat(repository.current.single().travelMode).isEqualTo(TravelMode.DRIVING)
    }

    @Test
    fun `o modo de transporte escolhido e salvo`() = runTest {
        TravelMode.entries.forEach { mode -> add("Casa ${mode.id}", LONG_LINK, "home", mode) }

        assertThat(repository.current.map { it.travelMode }).containsExactlyElementsIn(TravelMode.entries).inOrder()
    }
}

class UpdateLocationUseCaseTest {
    private val resolver = mockk<MapsLinkResolver>()
    private val original = location(id = 1, name = "Casa", mapsUrl = SHORT_LINK, destination = "Casa", createdAt = 10, updatedAt = 10)
    private val repository = FakeLocationRepository(listOf(original))
    private val update = UpdateLocationUseCase(repository, ValidateMapsLinkUseCase(resolver), now = { 99L })

    @Test
    fun `editar nome e icone com o mesmo link funciona sem rede`() = runTest {
        val result = update(1, "Casa nova", SHORT_LINK, "hotel")

        assertThat(result).isEqualTo(SaveLocationResult.Success(1))
        coVerify(exactly = 0) { resolver.resolve(any()) }
        val saved = repository.current.single()
        assertThat(saved.name).isEqualTo("Casa nova")
        assertThat(saved.iconId).isEqualTo("hotel")
        assertThat(saved.destination).isEqualTo("Casa")
        assertThat(saved.createdAt).isEqualTo(10)
        assertThat(saved.updatedAt).isEqualTo(99)
    }

    @Test
    fun `trocar o link revalida e atualiza o destino`() = runTest {
        val result = update(1, "Casa", LONG_LINK, "home")

        assertThat(result).isEqualTo(SaveLocationResult.Success(1))
        val saved = repository.current.single()
        assertThat(saved.mapsUrl).isEqualTo(LONG_LINK)
        assertThat(saved.latitude).isEqualTo(-23.5873788)
    }

    @Test
    fun `link novo invalido nao altera nada`() = runTest {
        val result = update(1, "Casa", "https://example.com", "home") as SaveLocationResult.Invalid

        assertThat(result.linkError).isEqualTo(MapsLinkError.NOT_MAPS_LINK)
        assertThat(repository.current.single()).isEqualTo(original)
    }

    @Test
    fun `nome vazio com link inalterado e recusado`() = runTest {
        val result = update(1, "  ", SHORT_LINK, "home") as SaveLocationResult.Invalid

        assertThat(result.nameError).isEqualTo(NameError.EMPTY)
        assertThat(repository.current.single()).isEqualTo(original)
    }

    @Test
    fun `local inexistente devolve NotFound`() = runTest {
        assertThat(update(7, "Casa", LONG_LINK, "home")).isEqualTo(SaveLocationResult.NotFound)
    }

    @Test
    fun `trocar o modo de transporte mexe so nele`() = runTest {
        val result = update(1, "Casa", SHORT_LINK, "home", TravelMode.WALKING)

        assertThat(result).isEqualTo(SaveLocationResult.Success(1))
        val saved = repository.current.single()
        assertThat(saved.travelMode).isEqualTo(TravelMode.WALKING)
        assertThat(saved.mapsUrl).isEqualTo(SHORT_LINK)
        assertThat(saved.name).isEqualTo("Casa")
    }

    @Test
    fun `sem informar o modo, o que estava salvo e mantido`() = runTest {
        repository.update(original.copy(travelMode = TravelMode.TRANSIT))

        update(1, "Casa nova", SHORT_LINK, "home")

        assertThat(repository.current.single().travelMode).isEqualTo(TravelMode.TRANSIT)
    }
}

class BuildDirectionsUrlUseCaseTest {
    private val build = BuildDirectionsUrlUseCase()

    @Test
    fun `prefere coordenadas, sem origin e com travelmode driving`() {
        val url = build(location(latitude = -23.5505, longitude = -46.6333, destination = "Casa"))

        assertThat(url).isEqualTo("https://www.google.com/maps/dir/?api=1&destination=-23.5505%2C-46.6333&travelmode=driving")
        assertThat(url).doesNotContain("origin")
    }

    @Test
    fun `sem coordenadas codifica o texto do destino`() {
        val url = build(location(latitude = null, longitude = null, destination = "Av. Paulista, 1578 - São Paulo"))

        assertThat(url).isEqualTo(
            "https://www.google.com/maps/dir/?api=1&destination=Av.%20Paulista%2C%201578%20-%20S%C3%A3o%20Paulo&travelmode=driving",
        )
    }

    @Test
    fun `coordenadas muito pequenas nao viram notacao cientifica`() {
        val url = build(location(latitude = 0.0001, longitude = 0.0))

        assertThat(url).contains("destination=0.0001%2C0&")
    }

    @Test
    fun `cada local abre a rota no seu modo de transporte`() {
        val expected = mapOf(
            TravelMode.DRIVING to "driving",
            TravelMode.WALKING to "walking",
            TravelMode.TRANSIT to "transit",
            TravelMode.BICYCLING to "bicycling",
        )

        expected.forEach { (mode, param) ->
            val url = build(location(latitude = -23.5505, longitude = -46.6333, travelMode = mode))

            assertThat(url).isEqualTo("https://www.google.com/maps/dir/?api=1&destination=-23.5505%2C-46.6333&travelmode=$param")
        }
    }

    @Test
    fun `sem destino utilizavel devolve null`() {
        assertThat(build(location(latitude = null, longitude = null, destination = null))).isNull()
        assertThat(build(location(latitude = null, longitude = null, destination = "  "))).isNull()
    }
}

class QueryAndCommandsTest {

    @Test
    fun `busca ignora maiusculas e acentos`() = runTest {
        val repo = FakeLocationRepository(
            listOf(
                location(id = 1, name = "Café do Zé", sortOrder = 0),
                location(id = 2, name = "Academia", sortOrder = 1),
                location(id = 3, name = "CAFETERIA", sortOrder = 2),
            ),
        )
        val search = GetLocationsUseCase(repo)

        assertThat(search("cafe").first().map { it.id }).containsExactly(1L, 3L).inOrder()
        assertThat(search("  ACADEM ").first().map { it.id }).containsExactly(2L)
        assertThat(search("").first()).hasSize(3)
        assertThat(search("zzz").first()).isEmpty()
    }

    @Test
    fun `favoritos filtram por favorito e por nome`() = runTest {
        val repo = FakeLocationRepository(
            listOf(
                location(id = 1, name = "Casa", isFavorite = true, sortOrder = 0),
                location(id = 2, name = "Casa de praia", isFavorite = false, sortOrder = 1),
                location(id = 3, name = "Trabalho", isFavorite = true, sortOrder = 2),
            ),
        )
        val favorites = GetFavoriteLocationsUseCase(repo)

        assertThat(favorites().first().map { it.id }).containsExactly(1L, 3L).inOrder()
        assertThat(favorites("casa").first().map { it.id }).containsExactly(1L)
    }

    @Test
    fun `favoritar alterna e desfavoritar volta ao estado anterior`() = runTest {
        val repo = FakeLocationRepository(listOf(location(id = 1)))
        val toggle = ToggleFavoriteUseCase(repo)

        toggle(1)
        assertThat(repo.current.single().isFavorite).isTrue()
        toggle(1)
        assertThat(repo.current.single().isFavorite).isFalse()
        toggle(99) // inexistente: não faz nada nem lança
        assertThat(repo.current).hasSize(1)
    }

    @Test
    fun `reordenar grava a nova ordem`() = runTest {
        val repo = FakeLocationRepository(
            listOf(location(id = 1, sortOrder = 0), location(id = 2, sortOrder = 1), location(id = 3, sortOrder = 2)),
        )

        ReorderLocationsUseCase(repo)(listOf(3, 1, 2))

        assertThat(repo.current.map { it.id }).containsExactly(3L, 1L, 2L).inOrder()
    }

    @Test
    fun `reordenar com lista vazia nao faz nada`() = runTest {
        val repo = FakeLocationRepository(listOf(location(id = 1, sortOrder = 5)))

        ReorderLocationsUseCase(repo)(emptyList())

        assertThat(repo.current.single().sortOrder).isEqualTo(5)
    }
}
