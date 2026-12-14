package com.rodrigoleao.meuslocais.core.widget

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WidgetGridTest {

    @Test
    fun `o tamanho padrao de 4 por 3 celulas mostra 3 colunas e 2 linhas`() {
        val grid = WidgetGrid.forSize(widthDp = 250, heightDp = 180)

        assertThat(grid).isEqualTo(WidgetGrid(columns = 3, rows = 2))
        assertThat(grid.capacity).isEqualTo(6)
    }

    @Test
    fun `um widget maior chega ao teto de 4 colunas e 3 linhas`() {
        assertThat(WidgetGrid.forSize(320, 320)).isEqualTo(WidgetGrid(4, 3))
        assertThat(WidgetGrid.forSize(2_000, 2_000)).isEqualTo(WidgetGrid(WidgetGrid.MAX_COLUMNS, WidgetGrid.MAX_ROWS))
    }

    @Test
    fun `um widget menor que um card ainda mostra um card`() {
        assertThat(WidgetGrid.forSize(0, 0)).isEqualTo(WidgetGrid(1, 1))
        assertThat(WidgetGrid.forSize(-10, 30)).isEqualTo(WidgetGrid(1, 1))
        assertThat(WidgetGrid.forSize(110, 110).capacity).isEqualTo(1)
    }

    @Test
    fun `a coluna so entra quando cabe inteira com o respiro das bordas`() {
        val twoColumns = 2 * WidgetGrid.CELL_WIDTH_DP + 2 * WidgetGrid.PADDING_DP

        assertThat(WidgetGrid.forSize(twoColumns, 500).columns).isEqualTo(2)
        assertThat(WidgetGrid.forSize(twoColumns - 1, 500).columns).isEqualTo(1)
    }

    @Test
    fun `a linha so entra quando cabe inteira com o respiro das bordas`() {
        val twoRows = 2 * WidgetGrid.CELL_HEIGHT_DP + 2 * WidgetGrid.PADDING_DP

        assertThat(WidgetGrid.forSize(500, twoRows).rows).isEqualTo(2)
        assertThat(WidgetGrid.forSize(500, twoRows - 1).rows).isEqualTo(1)
    }

    @Test
    fun `largura e altura sao independentes`() {
        assertThat(WidgetGrid.forSize(widthDp = 110, heightDp = 320)).isEqualTo(WidgetGrid(columns = 1, rows = 3))
        assertThat(WidgetGrid.forSize(widthDp = 320, heightDp = 110)).isEqualTo(WidgetGrid(columns = 4, rows = 1))
    }
}
