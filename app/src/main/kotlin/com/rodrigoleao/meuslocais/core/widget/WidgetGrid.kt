package com.rodrigoleao.meuslocais.core.widget

/**
 * Quantas colunas e linhas de cards cabem num widget de um dado tamanho. O widget não rola: mostra os
 * primeiros favoritos que cabem, na ordem da grade, e o que não cabe espera o usuário aumentá-lo.
 */
data class WidgetGrid(val columns: Int, val rows: Int) {

    val capacity: Int get() = columns * rows

    companion object {
        /** Espaço de um card com a folga entre eles. */
        const val CELL_WIDTH_DP = 72
        const val CELL_HEIGHT_DP = 84

        /** Respiro entre a borda do widget e os cards, de cada lado. */
        const val PADDING_DP = 4

        const val MAX_COLUMNS = 4
        const val MAX_ROWS = 3

        /** Cabe ao menos um card, mesmo num widget menor que isso: o launcher pode informar tamanhos imprecisos. */
        fun forSize(widthDp: Int, heightDp: Int): WidgetGrid = WidgetGrid(
            columns = ((widthDp - 2 * PADDING_DP) / CELL_WIDTH_DP).coerceIn(1, MAX_COLUMNS),
            rows = ((heightDp - 2 * PADDING_DP) / CELL_HEIGHT_DP).coerceIn(1, MAX_ROWS),
        )
    }
}
