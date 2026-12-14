package com.rodrigoleao.meuslocais.domain.model

/** Quantas colunas tem a grade de locais, no Início e em Favoritos. O usuário escolhe nos Ajustes. */
enum class GridColumns(val count: Int) {
    TWO(2),
    THREE(3),
    FOUR(4),
    ;

    companion object {
        /** Duas colunas: os cards maiores, como o app sempre foi. */
        val DEFAULT = TWO

        /** O valor guardado é o número de colunas; qualquer outro (ou nenhum) volta ao [DEFAULT]. */
        fun fromCount(count: Int?): GridColumns = entries.firstOrNull { it.count == count } ?: DEFAULT
    }
}
