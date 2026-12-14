package com.rodrigoleao.meuslocais.feature

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.theme.MeusLocaisTheme
import com.rodrigoleao.meuslocais.domain.model.CityGrowth
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.favorites.FavoritesContent
import com.rodrigoleao.meuslocais.feature.favorites.FavoritesUiState
import com.rodrigoleao.meuslocais.feature.home.HomeContent
import com.rodrigoleao.meuslocais.feature.home.HomeUiState
import com.rodrigoleao.meuslocais.hasClickLabel
import com.rodrigoleao.meuslocais.str
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeAndFavoritesContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val casa = LocationUi(1, "Casa", "home", isFavorite = false, routeUrl = "https://www.google.com/maps/dir/?api=1&destination=Casa")
    private val trabalho = LocationUi(2, "Trabalho", "work", isFavorite = true, routeUrl = "https://www.google.com/maps/dir/?api=1&destination=Trabalho")

    private fun home(
        state: HomeUiState,
        query: String = "",
        onQueryChange: (String) -> Unit = {},
        onAdd: () -> Unit = {},
        onOpenRoute: (LocationUi) -> Unit = {},
        onToggleFavorite: (Long) -> Unit = {},
        onDetails: (Long) -> Unit = {},
        celebrateNewest: Boolean = false,
    ) = compose.setContent {
        MeusLocaisTheme(ThemeMode.NIGHT) {
            HomeContent(
                state, query, onQueryChange, onAdd, onOpenRoute, onToggleFavorite, onDetails,
                onReorder = {}, celebrateNewest = celebrateNewest,
            )
        }
    }

    private fun sceneDescription(built: Int) = str(R.string.home_scene_description, built, CityGrowth.MAX_LOCATIONS)

    private fun filled() = HomeUiState(locations = listOf(casa, trabalho), totalCount = 2, isLoading = false)

    @Test
    fun mapaVazioMostraAMensagemDoBriefingEOBotaoFlutuanteDeAdicionar() {
        home(HomeUiState(isLoading = false))

        compose.onNodeWithText(str(R.string.home_empty_title).uppercase()).assertIsDisplayed()
        compose.onNode(hasClickLabel(str(R.string.home_add))).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.home_search_hint)).assertDoesNotExist()
    }

    @Test
    fun enquantoCarregaNaoPiscaOEstadoVazio() {
        home(HomeUiState(isLoading = true))

        compose.onNodeWithText(str(R.string.home_empty_title).uppercase()).assertDoesNotExist()
    }

    @Test
    fun cartoesMostramOsNomesEABuscaAparece() {
        home(filled())

        compose.onNodeWithText("Casa").assertIsDisplayed()
        compose.onNodeWithText("Trabalho").assertIsDisplayed()
        compose.onNodeWithText(str(R.string.home_search_hint)).assertIsDisplayed()
    }

    @Test
    fun tocarNoCartaoAbreARotaDaqueleLocal() {
        var opened: LocationUi? = null
        home(filled(), onOpenRoute = { opened = it })

        compose.onNodeWithText("Trabalho").performClick()

        assertThat(opened).isEqualTo(trabalho)
    }

    @Test
    fun estrelaEInfoNaoAbremARota() {
        var opened = 0
        var toggled: Long? = null
        var details: Long? = null
        home(filled(), onOpenRoute = { opened++ }, onToggleFavorite = { toggled = it }, onDetails = { details = it })

        compose.onNode(hasClickLabel(str(R.string.action_favorite))).performClick()
        compose.onNode(hasClickLabel(str(R.string.card_details, "Trabalho"))).performClick()

        assertThat(toggled).isEqualTo(1L)
        assertThat(details).isEqualTo(2L)
        assertThat(opened).isEqualTo(0)
    }

    @Test
    fun favoritoTemORotuloDeRemover() {
        home(filled())

        compose.onNode(hasClickLabel(str(R.string.action_unfavorite))).assertIsDisplayed()
    }

    @Test
    fun botaoFlutuanteChamaOCadastro() {
        var added = 0
        home(filled(), onAdd = { added++ })

        compose.onNode(hasClickLabel(str(R.string.home_add))).performClick()

        assertThat(added).isEqualTo(1)
    }

    @Test
    fun botaoFlutuanteFicaNaTelaMesmoRolandoAteOFimDaLista() {
        val muitos = (1..40).map { LocationUi(it.toLong(), "Local $it", "home", isFavorite = false, routeUrl = "https://www.google.com/maps/dir/?api=1&destination=$it") }
        home(HomeUiState(locations = muitos, totalCount = muitos.size, isLoading = false))

        compose.onNode(hasScrollAction()).performScrollToIndex(muitos.size)

        compose.onNodeWithText("Local 40").assertIsDisplayed()
        compose.onNode(hasClickLabel(str(R.string.home_add))).assertIsDisplayed()
    }

    @Test
    fun digitarNaBuscaAvisaAQuemEstaOuvindo() {
        var query by mutableStateOf("")
        compose.setContent {
            MeusLocaisTheme(ThemeMode.NIGHT) {
                HomeContent(filled(), query, { query = it }, {}, {}, {}, {}, {})
            }
        }

        compose.onNodeWithText(str(R.string.home_search_hint)).performTextInput("cas")

        assertThat(query).isEqualTo("cas")
    }

    @Test
    fun buscaSemResultadoMostraNadaPorAqui() {
        home(HomeUiState(locations = emptyList(), totalCount = 2, isLoading = false), query = "zzz")

        compose.onNodeWithText(str(R.string.home_search_empty_title).uppercase()).assertIsDisplayed()
        compose.onNodeWithText(str(R.string.home_empty_title).uppercase()).assertDoesNotExist()
    }

    @Test
    fun dicaDeReordenarSoApareceSemBuscaECommaisDeUmLocal() {
        home(filled())
        compose.onNodeWithText(str(R.string.home_reorder_hint)).assertIsDisplayed()
    }

    @Test
    fun comBuscaAtivaADicaDeReordenarSome() {
        home(filled(), query = "a")
        compose.onNodeWithText(str(R.string.home_reorder_hint)).assertDoesNotExist()
    }

    // --- Cenário que cresce ---

    @Test
    fun cenarioComecaVazioComOMapaVazio() {
        home(HomeUiState(isLoading = false))

        compose.onNodeWithContentDescription(sceneDescription(0)).assertIsDisplayed()
    }

    @Test
    fun cenarioAcompanhaOTotalDeLocaisEnaoOQueABuscaMostra() {
        // Dois locais salvos, nenhum aparece na busca: o cenário continua com 2 peças.
        home(HomeUiState(locations = emptyList(), totalCount = 2, isLoading = false), query = "zzz")

        compose.onNodeWithContentDescription(sceneDescription(2)).assertIsDisplayed()
    }

    @Test
    fun cidadeCompletaNaoPassaDoMaximo() {
        home(HomeUiState(locations = emptyList(), totalCount = CityGrowth.MAX_LOCATIONS + 40, isLoading = false))

        compose.onNodeWithContentDescription(sceneDescription(CityGrowth.MAX_LOCATIONS)).assertIsDisplayed()
    }

    @Test
    fun celebrarAPecaNovaNaoMudaOCenarioNemQuebra() {
        home(filled(), celebrateNewest = true)

        compose.waitForIdle()
        compose.onNodeWithContentDescription(sceneDescription(2)).assertIsDisplayed()
        compose.onNodeWithText("Casa").assertIsDisplayed()
    }

    @Test
    fun cenarioCrescendoDeUmEmUmLocalNuncaQuebra() {
        var total by mutableStateOf(0)
        compose.setContent {
            MeusLocaisTheme(ThemeMode.DAY) {
                HomeContent(
                    HomeUiState(totalCount = total, isLoading = false), "", {}, {}, {}, {}, {}, {},
                    celebrateNewest = true,
                )
            }
        }

        for (n in 0..CityGrowth.MAX_LOCATIONS + 1) {
            total = n
            compose.waitForIdle()
            compose.onNodeWithContentDescription(sceneDescription(minOf(n, CityGrowth.MAX_LOCATIONS))).assertIsDisplayed()
        }
    }

    // --- Favoritos ---

    @Test
    fun favoritosVazioMostraAMensagem() {
        compose.setContent {
            MeusLocaisTheme(ThemeMode.NIGHT) { FavoritesContent(FavoritesUiState(isLoading = false), {}, {}, {}) }
        }

        compose.onNodeWithText(str(R.string.favorites_empty_title).uppercase()).assertIsDisplayed()
    }

    @Test
    fun favoritosListaOsLocaisEPermiteDesfavoritar() {
        var toggled: Long? = null
        compose.setContent {
            MeusLocaisTheme(ThemeMode.NIGHT) {
                FavoritesContent(FavoritesUiState(listOf(trabalho), isLoading = false), {}, { toggled = it }, {})
            }
        }

        compose.onAllNodesWithText("Trabalho").assertCountEquals(1)
        compose.onNode(hasClickLabel(str(R.string.action_unfavorite))).performClick()

        assertThat(toggled).isEqualTo(2L)
    }
}
