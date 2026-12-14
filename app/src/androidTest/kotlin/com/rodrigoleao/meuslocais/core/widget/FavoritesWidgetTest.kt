package com.rodrigoleao.meuslocais.core.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SPRITE_PALETTE
import com.rodrigoleao.meuslocais.core.designsystem.theme.Palette
import com.rodrigoleao.meuslocais.feature.widget.FavoritesWidgetProvider
import kotlin.math.roundToInt
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * O desenho dos cards e a montagem do widget. O `RemoteViews` é inflado aqui mesmo, sem launcher: o que
 * não dá para conferir sem um (o toque de cada card) foi conferido no emulador.
 */
@RunWith(AndroidJUnit4::class)
class FavoritesWidgetTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val density = context.resources.displayMetrics.density

    private val ink = Palette.DeepBlue.toArgb()
    private val accent = Palette.Yellow.toArgb()
    private val cream = Palette.Cream.toArgb()

    private val cellIds = listOf(
        listOf(R.id.cell_0_0, R.id.cell_0_1, R.id.cell_0_2, R.id.cell_0_3),
        listOf(R.id.cell_1_0, R.id.cell_1_1, R.id.cell_1_2, R.id.cell_1_3),
        listOf(R.id.cell_2_0, R.id.cell_2_1, R.id.cell_2_2, R.id.cell_2_3),
    )
    private val rowIds = listOf(R.id.row_0, R.id.row_1, R.id.row_2)

    private fun items(count: Int) = (1..count).map { WidgetItem(it.toLong(), "Local $it", "home") }

    /** Infla o widget como o launcher faria e devolve a raiz. */
    private fun inflate(widthDp: Int, heightDp: Int, items: List<WidgetItem>): View =
        inflate(FavoritesWidget.views(context, widthDp, heightDp, items))

    private fun inflate(views: RemoteViews): View {
        var root: View? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync { root = views.apply(context, FrameLayout(context)) }
        return root!!
    }

    private fun View.visibleCells(): List<List<Boolean>> =
        cellIds.map { row -> row.map { findViewById<View>(it).visibility == View.VISIBLE } }

    private fun View.visibleRows(): List<Boolean> = rowIds.map { findViewById<View>(it).visibility == View.VISIBLE }

    private fun View.visibleCount(): Int = visibleCells().sumOf { row -> row.count { it } }

    // --- Montagem do widget ---

    @Test
    fun oWidgetEstaDeclaradoNoManifestoEEhRedimensionavel() {
        val provider = AppWidgetManager.getInstance(context)
            .getInstalledProvidersForPackage(context.packageName, null)
            .firstOrNull { it.provider.className == FavoritesWidgetProvider::class.java.name }

        assertThat(provider).isNotNull()
        assertThat(provider!!.minResizeWidth).isGreaterThan(0)
        assertThat(provider.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL).isNotEqualTo(0)
        assertThat(provider.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL).isNotEqualTo(0)
    }

    @Test
    fun mostraSoOsFavoritosQueCabemNaOrdemDaGrade() {
        val root = inflate(widthDp = 250, heightDp = 180, items = items(8)) // 3 colunas x 2 linhas

        assertThat(root.visibleCount()).isEqualTo(6)
        assertThat(root.visibleCells()[0]).containsExactly(true, true, true, false).inOrder()
        assertThat(root.visibleCells()[1]).containsExactly(true, true, true, false).inOrder()
        assertThat(root.visibleRows()).containsExactly(true, true, false).inOrder()
        assertThat(root.findViewById<View>(R.id.widget_empty).visibility).isEqualTo(View.GONE)
    }

    @Test
    fun umWidgetGrandeUsaAsQuatroColunasEATerceiraLinha() {
        val root = inflate(widthDp = 320, heightDp = 320, items = items(5))

        assertThat(root.visibleCells()[0]).containsExactly(true, true, true, true).inOrder()
        assertThat(root.visibleCells()[1]).containsExactly(true, false, false, false).inOrder()
        assertThat(root.visibleRows()).containsExactly(true, true, false).inOrder()
    }

    @Test
    fun umWidgetPequenoMostraSoOPrimeiroFavorito() {
        val root = inflate(widthDp = 110, heightDp = 110, items = items(3))

        assertThat(root.visibleCount()).isEqualTo(1)
        assertThat(root.visibleCells()[0][0]).isTrue()
    }

    @Test
    fun comMenosFavoritosQueEspacoNaoSobraCelulaNemLinhaVazia() {
        val root = inflate(widthDp = 250, heightDp = 180, items = items(1))

        assertThat(root.visibleCount()).isEqualTo(1)
        assertThat(root.visibleRows()).containsExactly(true, false, false).inOrder()
    }

    @Test
    fun cadaCardDescreveAAcaoParaOLeitorDeTela() {
        val root = inflate(widthDp = 250, heightDp = 180, items = items(2))

        assertThat(root.findViewById<View>(R.id.cell_0_0).contentDescription).isEqualTo("Abrir rota para Local 1")
        assertThat(root.findViewById<View>(R.id.cell_0_1).contentDescription).isEqualTo("Abrir rota para Local 2")
    }

    @Test
    fun semFavoritosMostraOAvisoEEscondeAsLinhas() {
        val root = inflate(widthDp = 250, heightDp = 180, items = emptyList())

        assertThat(root.findViewById<View>(R.id.widget_empty).visibility).isEqualTo(View.VISIBLE)
        assertThat(root.visibleRows()).containsExactly(false, false, false)
        assertThat(root.visibleCount()).isEqualTo(0)
    }

    @Test
    fun medidasZeradasUsamOTamanhoMinimoEmVezDeQuebrar() {
        val root = inflate(widthDp = 0, heightDp = 0, items = items(4))

        assertThat(root.visibleCount()).isEqualTo(1)
    }

    // --- Tamanhos ---

    private fun legacyOptions() = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 400)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 250)
    }

    @Test
    fun aListaDeTamanhosDoSistemaTemPrioridadeNoAndroid12() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        val options = legacyOptions().apply {
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(SizeF(250f, 250f), SizeF(400f, 110f)))
        }

        assertThat(FavoritesWidget.sizesOf(context, options)).containsExactly(WidgetSize(250, 250), WidgetSize(400, 110)).inOrder()
    }

    @Test
    fun semListaUsaOParDaOrientacaoAtual() {
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        // Só as medidas antigas: vale a altura máxima no retrato (é a altura real ali) e a largura máxima na paisagem.
        val expected = if (landscape) WidgetSize(400, 110) else WidgetSize(250, 250)
        assertThat(FavoritesWidget.sizesOf(context, legacyOptions())).containsExactly(expected)
    }

    @Test
    fun semNenhumaMedidaUsaOTamanhoPadrao() {
        assertThat(FavoritesWidget.sizesOf(context, Bundle())).containsExactly(WidgetSize(250, 110))
    }

    @Test
    fun tamanhosInvalidosDaListaSaoIgnorados() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        val options = Bundle().apply {
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(SizeF(0f, 0f), SizeF(-5f, 100f)))
        }

        assertThat(FavoritesWidget.sizesOf(context, options)).containsExactly(WidgetSize(250, 110))
    }

    @Test
    fun umTabletQueGiraGanhaUmDesenhoParaCadaGrade() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        val retrato = WidgetSize(250, 250) // 3 colunas x 2 linhas = 6 cards
        val paisagem = WidgetSize(400, 110) // 4 colunas x 1 linha = 4 cards

        val root = inflate(FavoritesWidget.responsiveViews(context, listOf(retrato, paisagem), items(8)))

        // O sistema escolhe um dos dois pelo tamanho da tela; qualquer um dos dois é uma grade completa.
        assertThat(root.visibleCount()).isIn(listOf(6, 4))
    }

    @Test
    fun tamanhosComAMesmaGradeGeramUmWidgetNormal() {
        val root = inflate(FavoritesWidget.responsiveViews(context, listOf(WidgetSize(250, 180), WidgetSize(260, 190)), items(8)))

        assertThat(root.visibleCount()).isEqualTo(6)
    }

    // --- Desenho dos cards ---

    @Test
    fun oCardTemOTamanhoDaCelula() {
        val (width, height) = WidgetCards.cardSize(density)

        val card = WidgetCards.card(context, "Casa da vovó", "home", density)

        assertThat(card.width).isEqualTo(width)
        assertThat(card.height).isEqualTo(height)
    }

    @Test
    fun oCardTemBordaAmarelaMiolosCremeENomeEscuro() {
        val card = WidgetCards.card(context, "Academia", "gym", density)
        val gap = density.roundToInt()
        val middleLeft = card.getPixel(gap + (3 * density).toInt(), card.height / 2)

        assertThat(card.getPixel(0, 0)).isEqualTo(0) // a folga entre os cards é transparente
        assertThat(card.getPixel(gap, card.height / 2)).isEqualTo(accent)
        assertThat(middleLeft).isEqualTo(cream)
        assertThat(pixels(card).count { it == ink }).isGreaterThan(0) // o nome e o contorno do sprite
    }

    @Test
    fun oCardUsaSoCoresDaPaletaSemSuavizacao() {
        val allowed = SPRITE_PALETTE.values.toSet() + 0

        IconCatalog.all.forEach { option ->
            val colors = pixels(WidgetCards.card(context, "Aeroporto de Congonhas", option.id, density)).toSet()

            assertThat(allowed.containsAll(colors)).isTrue()
        }
    }

    @Test
    fun umNomeLongoNaoPassaDaBorda() {
        val card = WidgetCards.card(context, "Aeroporto de Congonhas e arredores", "airport", density)
        val edge = ((1 + 2) * density).toInt() // folga + borda: ali só pode haver amarelo ou nada
        val outside = (0 until card.height).flatMap { y ->
            (0 until edge).map { x -> card.getPixel(x, y) } + (card.width - edge until card.width).map { x -> card.getPixel(x, y) }
        }

        assertThat(outside.none { it == ink || it == cream }).isTrue()
    }

    @Test
    fun iconesDiferentesDaoCardsDiferentes() {
        val home = pixels(WidgetCards.card(context, "Igual", "home", density))
        val gym = pixels(WidgetCards.card(context, "Igual", "gym", density))

        assertThat(home.toList()).isNotEqualTo(gym.toList())
    }

    @Test
    fun iconeDesconhecidoCaiNoIconeOutros() {
        val unknown = pixels(WidgetCards.card(context, "Igual", "de-uma-versao-futura", density))
        val other = pixels(WidgetCards.card(context, "Igual", "other", density))

        assertThat(unknown.toList()).isEqualTo(other.toList())
    }

    @Test
    fun umNomeDe8LetrasCabeNumaLinhaEmQualquerDensidadeComum() {
        // "Paulista" quebrava no meio ("Paulist" / "a") no tablet de 2,0, onde o miolo do card tinha 7,5 letras.
        listOf(1.5f, 2f, 2.25f, 2.625f, 3f, 3.5f, 4f).forEach { density ->
            val layout = WidgetCards.nameLayout(context, "Paulista", density)

            assertThat(layout.lineCount).isEqualTo(1)
        }
    }

    @Test
    fun umNomeLongoOcupaNoMaximoDuasLinhasComReticencias() {
        val layout = WidgetCards.nameLayout(context, "Aeroporto de Congonhas e arredores", density)

        assertThat(layout.lineCount).isEqualTo(2)
    }

    @Test
    fun aLetraTemSempreUmMultiploDe8PixelsParaFicarNitida() {
        listOf(1f, 1.5f, 2f, 2.625f, 3f, 3.5f, 4f).forEach { density ->
            assertThat(WidgetCards.textSizePx(density) % 8).isEqualTo(0)
            assertThat(WidgetCards.textSizePx(density)).isAtLeast(8)
        }
    }

    @Test
    fun oAvisoDeVazioTemOTamanhoPedidoEDesenhaOTitulo() {
        val width = (242 * density).toInt()
        val height = (172 * density).toInt()

        val bitmap = WidgetCards.empty(context, "Nenhum favorito ainda", "Toque na estrela de um local.", width, height, density)

        assertThat(bitmap.width).isEqualTo(width)
        assertThat(bitmap.height).isEqualTo(height)
        assertThat(pixels(bitmap).count { it == accent }).isGreaterThan(0)
        assertThat(pixels(bitmap).count { it == cream }).isGreaterThan(0)
    }

    private fun pixels(bitmap: android.graphics.Bitmap): IntArray =
        IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
}
