package com.rodrigoleao.meuslocais.feature.form

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.MainDispatcherRule
import com.rodrigoleao.meuslocais.domain.FakeLocationRepository
import com.rodrigoleao.meuslocais.domain.location
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkError
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.repository.LocationRepository
import com.rodrigoleao.meuslocais.domain.repository.MapsLinkResolver
import com.rodrigoleao.meuslocais.domain.usecase.AddLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationByIdUseCase
import com.rodrigoleao.meuslocais.domain.usecase.NameError
import com.rodrigoleao.meuslocais.domain.usecase.UpdateLocationUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ValidateMapsLinkUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class LocationFormViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val resolver = mockk<MapsLinkResolver>()
    private val validate = ValidateMapsLinkUseCase(resolver)
    private val longLink = "https://www.google.com/maps/place/Parque+Ibirapuera/@-23.58,-46.65,17z"

    private fun viewModel(
        repository: LocationRepository,
        handle: SavedStateHandle = SavedStateHandle(),
    ) = LocationFormViewModel(
        savedStateHandle = handle,
        addLocation = AddLocationUseCase(repository, validate),
        updateLocation = UpdateLocationUseCase(repository, validate),
        getLocationById = GetLocationByIdUseCase(repository),
        validateLink = validate,
    )

    @Test
    fun `salvar um local novo grava no fim e avisa que foi salvo`() = runTest {
        val repository = FakeLocationRepository()
        val viewModel = viewModel(repository)
        viewModel.onLinkChange(longLink)
        viewModel.onNameChange("  Parque  ")
        viewModel.onIconChange("park")

        viewModel.onSave()

        assertThat(viewModel.events.first()).isEqualTo(FormEvent.Saved(wasEditing = false))
        val saved = repository.current.single()
        assertThat(saved.name).isEqualTo("Parque")
        assertThat(saved.iconId).isEqualTo("park")
    }

    @Test
    fun `campos vazios mostram os dois erros e nada e salvo`() = runTest {
        val repository = FakeLocationRepository()
        val viewModel = viewModel(repository)

        viewModel.onSave()

        val state = viewModel.uiState.value
        assertThat(state.nameError).isEqualTo(NameError.EMPTY)
        assertThat(state.linkError).isEqualTo(MapsLinkError.EMPTY)
        assertThat(state.isSaving).isFalse()
        assertThat(repository.current).isEmpty()
    }

    @Test
    fun `digitar de novo limpa o erro do campo`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())
        viewModel.onSave()

        viewModel.onNameChange("Casa")
        viewModel.onLinkChange(longLink)

        assertThat(viewModel.uiState.value.nameError).isNull()
        assertThat(viewModel.uiState.value.linkError).isNull()
    }

    @Test
    fun `link que nao e do Maps volta como erro no campo do link`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())
        viewModel.onLinkChange("https://example.com/qualquer")
        viewModel.onNameChange("Casa")

        viewModel.onSave()

        assertThat(viewModel.uiState.value.linkError).isEqualTo(MapsLinkError.NOT_MAPS_LINK)
        assertThat(viewModel.uiState.value.nameError).isNull()
    }

    @Test
    fun `link curto que nao abre vira erro de link curto e deixa tentar de novo`() = runTest {
        coEvery { resolver.resolve(any()) } returns null
        val viewModel = viewModel(FakeLocationRepository())
        viewModel.onLinkChange("https://maps.app.goo.gl/abc")
        viewModel.onNameChange("Casa")

        viewModel.onSave()

        assertThat(viewModel.uiState.value.linkError).isEqualTo(MapsLinkError.SHORT_LINK_UNRESOLVED)
        assertThat(viewModel.uiState.value.isSaving).isFalse()
    }

    @Test
    fun `a verificacao rapida reconhece o formato do link enquanto digita`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())

        viewModel.onLinkChange("https://maps.app.goo.gl/abc")
        assertThat(viewModel.uiState.value.linkRecognized).isTrue()

        viewModel.onLinkChange("isto nao e link")
        assertThat(viewModel.uiState.value.linkRecognized).isFalse()
    }

    @Test
    fun `o nome e limitado ao tamanho maximo`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())

        viewModel.onNameChange("a".repeat(40))

        assertThat(viewModel.name.value).hasLength(Location.NAME_MAX_LENGTH)
    }

    @Test
    fun `colar com a area de transferencia vazia avisa`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())

        viewModel.onPaste(null)

        assertThat(viewModel.events.first()).isEqualTo(FormEvent.ClipboardEmpty)
        assertThat(viewModel.link.value).isEmpty()
    }

    @Test
    fun `colar um texto sem link do Maps avisa e nao altera o campo`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())

        viewModel.onPaste("oi, tudo bem?")

        assertThat(viewModel.events.first()).isEqualTo(FormEvent.ClipboardHasNoLink)
        assertThat(viewModel.link.value).isEmpty()
    }

    @Test
    fun `colar o texto de compartilhar do Maps fica so com a url`() = runTest {
        val viewModel = viewModel(FakeLocationRepository())

        viewModel.onPaste("Parque Ibirapuera\nhttps://maps.app.goo.gl/AbCdEf123")

        assertThat(viewModel.link.value).isEqualTo("https://maps.app.goo.gl/AbCdEf123")
        assertThat(viewModel.uiState.value.linkRecognized).isTrue()
    }

    @Test
    fun `erro inesperado ao gravar libera o botao e avisa`() = runTest {
        val repository = mockk<LocationRepository>()
        coEvery { repository.add(any()) } throws IllegalStateException("banco indisponivel")
        val viewModel = viewModel(repository)
        viewModel.onLinkChange(longLink)
        viewModel.onNameChange("Parque")

        viewModel.onSave()

        assertThat(viewModel.events.first()).isEqualTo(FormEvent.SaveFailed)
        assertThat(viewModel.uiState.value.isSaving).isFalse()
    }

    // --- edição ---

    private fun editing(repository: FakeLocationRepository, id: Long = 1) =
        viewModel(repository, SavedStateHandle(mapOf("id" to id)))

    @Test
    fun `editar carrega o local salvo nos campos`() = runTest {
        val repository = FakeLocationRepository(
            listOf(location(id = 1, name = "Casa", mapsUrl = longLink, iconId = "home")),
        )

        val viewModel = editing(repository)

        assertThat(viewModel.uiState.value.isEditing).isTrue()
        assertThat(viewModel.uiState.value.isLoading).isFalse()
        assertThat(viewModel.name.value).isEqualTo("Casa")
        assertThat(viewModel.link.value).isEqualTo(longLink)
        assertThat(viewModel.iconId.value).isEqualTo("home")
        assertThat(viewModel.uiState.value.linkRecognized).isTrue()
    }

    @Test
    fun `editar so o nome nao consulta a rede e mantem o destino`() = runTest {
        val repository = FakeLocationRepository(
            listOf(location(id = 1, name = "Casa", mapsUrl = longLink, destination = "Parque Ibirapuera")),
        )
        val viewModel = editing(repository)

        viewModel.onNameChange("Casa nova")
        viewModel.onSave()

        assertThat(viewModel.events.first()).isEqualTo(FormEvent.Saved(wasEditing = true))
        assertThat(repository.current.single().name).isEqualTo("Casa nova")
        assertThat(repository.current.single().destination).isEqualTo("Parque Ibirapuera")
        coVerify(exactly = 0) { resolver.resolve(any()) }
    }

    @Test
    fun `editar um local que foi excluido avisa que nao existe`() = runTest {
        val viewModel = editing(FakeLocationRepository(), id = 99)

        assertThat(viewModel.events.first()).isEqualTo(FormEvent.NotFound)
    }

    @Test
    fun `o que o usuario ja digitou vence o banco depois que o processo e recriado`() = runTest {
        val repository = FakeLocationRepository(listOf(location(id = 1, name = "Casa", mapsUrl = longLink)))
        val handle = SavedStateHandle(mapOf("id" to 1L, "name" to "Digitado", "link" to longLink, "loaded" to true))

        val viewModel = viewModel(repository, handle)

        assertThat(viewModel.name.value).isEqualTo("Digitado")
    }
}
