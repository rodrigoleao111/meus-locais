package com.rodrigoleao.meuslocais.feature

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.LocationCard
import com.rodrigoleao.meuslocais.core.designsystem.theme.MeusLocaisTheme
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode
import com.rodrigoleao.meuslocais.feature.common.LocationUi
import com.rodrigoleao.meuslocais.feature.favorites.FavoritesContent
import com.rodrigoleao.meuslocais.feature.favorites.FavoritesUiState
import com.rodrigoleao.meuslocais.feature.home.HomeContent
import com.rodrigoleao.meuslocais.feature.home.HomeUiState
import com.rodrigoleao.meuslocais.hasClickLabel
import com.rodrigoleao.meuslocais.str
import kotlin.math.roundToInt
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A grade de 2, 3 ou 4 colunas e o card que se ajusta à largura de cada uma.
 *
 * A regra de teste só aceita um `setContent` por teste, então o que muda entre uma opção e outra
 * (colunas, locais, largura do card) fica em estado e é trocado com [show] e [showCard].
 */
@RunWith(AndroidJUnit4::class)
class GridColumnsContentTest {

    @get:Rule
    val compose = createComposeRule()

    private fun place(id: Int, name: String, favorite: Boolean = false) =
        LocationUi(id.toLong(), name, "home", favorite, routeUrl = "https://www.google.com/maps/dir/?api=1&destination=$id")

    /** Cinco locais: enchem a primeira linha em qualquer opção e ainda sobra para a segunda. */
    private fun places(favorite: Boolean = false) = (1..5).map { place(it, "Ponto $it", favorite) }

    // --- Início e Favoritos ---

    private var columns by mutableStateOf(GridColumns.TWO)
    private var locations by mutableStateOf(emptyList<LocationUi>())

    private fun showHome() = compose.setContent {
        MeusLocaisTheme(ThemeMode.NIGHT) {
            HomeContent(
                HomeUiState(locations, totalCount = locations.size, columns = columns, isLoading = false),
                query = "", onQueryChange = {}, onAdd = {}, onOpenRoute = {}, onToggleFavorite = {}, onDetails = {}, onReorder = {},
            )
        }
    }

    private fun show(newColumns: GridColumns, newLocations: List<LocationUi>) {
        compose.runOnIdle {
            columns = newColumns
            locations = newLocations
        }
        compose.waitForIdle()
    }

    private fun cardBounds(name: String): Rect =
        compose.onNode(hasClickLabel(str(R.string.card_open_route, name))).fetchSemanticsNode().boundsInRoot

    /** O texto do nome em si: na árvore fundida ele some dentro do nó do card, então é preciso a árvore sem fusão. */
    private fun nameBounds(name: String): Rect =
        compose.onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    /** Quantos cards há em cada linha visível, de cima para baixo, medidos pelo topo do nome de cada um. */
    private fun cardsPerRow(): List<Int> =
        compose.onAllNodesWithText("Ponto", substring = true).fetchSemanticsNodes()
            .map { it.boundsInRoot.top.roundToInt() }
            .groupingBy { it }.eachCount().toSortedMap().values.toList()

    @Test
    fun inicioMostraAQuantidadeEscolhidaDeCartoesPorLinha() {
        showHome()

        GridColumns.entries.forEach { option ->
            show(option, places())

            // 5 locais: a 1ª linha enche e o que sobra vai para a 2ª (2 colunas: 2+2, 3 colunas: 3+2, 4 colunas: 4+1).
            assertThat(cardsPerRow().take(2)).containsExactly(option.count, minOf(option.count, 5 - option.count)).inOrder()
        }
    }

    @Test
    fun favoritosMostraAQuantidadeEscolhidaDeCartoesPorLinha() {
        compose.setContent {
            MeusLocaisTheme(ThemeMode.NIGHT) {
                FavoritesContent(
                    FavoritesUiState(locations, columns, isLoading = false),
                    onOpenRoute = {}, onToggleFavorite = {}, onDetails = {},
                )
            }
        }

        GridColumns.entries.forEach { option ->
            show(option, places(favorite = true))

            assertThat(cardsPerRow().first()).isEqualTo(option.count)
        }
    }

    @Test
    fun trocarAsColunasMantemOsMesmosLocaisNaMesmaOrdem() {
        showHome()
        show(GridColumns.TWO, places())
        val firstLeft = cardBounds("Ponto 1").left

        show(GridColumns.FOUR, places())

        // O 1º continua na ponta esquerda, o 2º vem logo depois dele na mesma linha e o 5º desce para a linha de baixo.
        assertThat(cardBounds("Ponto 1").left).isEqualTo(firstLeft)
        assertThat(cardBounds("Ponto 2").left).isAtLeast(cardBounds("Ponto 1").right)
        assertThat(cardBounds("Ponto 2").top).isEqualTo(cardBounds("Ponto 1").top)
        assertThat(cardBounds("Ponto 5").top).isGreaterThan(cardBounds("Ponto 1").bottom)
    }

    // --- Tudo cabe na tela ---

    @Test
    fun emTodasAsOpcoesOsCartoesCabemNaLarguraDaTelaSemSeSobrepor() {
        showHome()
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot

        GridColumns.entries.forEach { option ->
            show(option, places())

            val firstRow = (1..option.count).map { cardBounds("Ponto $it") }

            firstRow.forEach { card ->
                assertThat(card.left).isAtLeast(screen.left)
                assertThat(card.right).isAtMost(screen.right)
            }
            firstRow.zipWithNext().forEach { (left, right) -> assertThat(left.right).isAtMost(right.left) }
        }
    }

    @Test
    fun nomeLongoNaoEstouraOCartaoEOsCartoesDaLinhaTemAMesmaAltura() {
        showHome()

        listOf("Supermercado Extra Norte", "Pneumoultramicroscopico").forEach { longo ->
            GridColumns.entries.forEach { option ->
                show(option, listOf(place(1, longo), place(2, "Casa")) + (3..option.count).map { place(it, "Ponto $it") })

                val card = cardBounds(longo)
                val name = nameBounds(longo)
                assertThat(name.left).isAtLeast(card.left)
                assertThat(name.right).isAtMost(card.right)
                assertThat(name.bottom).isAtMost(card.bottom)
                // O nome reserva duas linhas: o card de nome curto não fica mais baixo que o de nome longo.
                assertThat(cardBounds("Casa").height).isEqualTo(card.height)
            }
        }
    }

    // --- O card em cada largura ---

    /** Larguras que 2, 3 e 4 colunas dão a um card num celular de ~390dp. */
    private val widths = listOf(173, 113, 84)

    private var cardWidth by mutableStateOf(173)
    private var opened = 0
    private var toggled = 0
    private var detailsOpened = 0

    private fun showCard() = compose.setContent {
        MeusLocaisTheme(ThemeMode.NIGHT) {
            Box(Modifier.width(cardWidth.dp)) {
                LocationCard(
                    name = "Casa", iconId = "home", isFavorite = false,
                    onClick = { opened++ }, onToggleFavorite = { toggled++ }, onDetails = { detailsOpened++ },
                )
            }
        }
    }

    private fun showCard(width: Int) {
        compose.runOnIdle { cardWidth = width }
        compose.waitForIdle()
    }

    @Test
    fun estrelaEInfoRespondemEmTodasAsLarguras() {
        showCard()

        widths.forEach { width ->
            showCard(width)
            opened = 0
            toggled = 0
            detailsOpened = 0

            compose.onNode(hasClickLabel(str(R.string.action_favorite))).performClick()
            compose.onNode(hasClickLabel(str(R.string.card_details, "Casa"))).performClick()
            assertThat(toggled).isEqualTo(1)
            assertThat(detailsOpened).isEqualTo(1)
            assertThat(opened).isEqualTo(0)

            compose.onNodeWithText("Casa").performClick()
            assertThat(opened).isEqualTo(1)
        }
    }

    @Test
    fun osAlvosDeToqueNuncaFicamMenoresQueTrintaEDoisDpNemSaemDoCard() {
        showCard()
        val minimum = with(compose.density) { 32.dp.toPx() }

        widths.forEach { width ->
            showCard(width)

            val card = cardBounds("Casa")
            val star = compose.onNode(hasClickLabel(str(R.string.action_favorite))).fetchSemanticsNode().boundsInRoot
            val info = compose.onNode(hasClickLabel(str(R.string.card_details, "Casa"))).fetchSemanticsNode().boundsInRoot

            listOf(star, info).forEach { target ->
                assertThat(target.width).isAtLeast(minimum)
                assertThat(target.height).isAtLeast(minimum)
                assertThat(target.left).isAtLeast(card.left)
                assertThat(target.right).isAtMost(card.right)
            }
            assertThat(star.right).isAtMost(info.left)
        }
    }

    @Test
    fun cardEstreitoSemBotoesNaoReservaAFileiraDeBotoes() {
        compose.setContent {
            MeusLocaisTheme(ThemeMode.NIGHT) {
                Column {
                    Box(Modifier.width(84.dp)) {
                        LocationCard("Com", "home", isFavorite = false, onClick = {}, onToggleFavorite = {}, onDetails = {})
                    }
                    Box(Modifier.width(84.dp)) { LocationCard("Sem", "home", isFavorite = false, onClick = {}) }
                }
            }
        }

        assertThat(cardBounds("Sem").height).isLessThan(cardBounds("Com").height)
    }
}
