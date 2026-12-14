package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.usecase.PlanShortcutsUseCase
import org.junit.Test

class PlanShortcutsUseCaseTest {

    private val plan = PlanShortcutsUseCase()

    private val casa = location(id = 1, name = "Casa", sortOrder = 0, isFavorite = true)
    private val trabalho = location(id = 2, name = "Trabalho", sortOrder = 1, isFavorite = false)
    private val academia = location(id = 3, name = "Academia", sortOrder = 2, isFavorite = true)

    @Test
    fun `os atalhos do toque longo sao so os favoritos`() {
        val result = plan(listOf(casa, trabalho, academia), pinnedIds = emptySet())

        assertThat(result.dynamic.map { it.name }).containsExactly("Casa", "Academia").inOrder()
    }

    @Test
    fun `seguem a ordem da grade e nao a ordem em que a lista chegou`() {
        val result = plan(listOf(academia, trabalho, casa), pinnedIds = emptySet())

        assertThat(result.dynamic.map { it.name }).containsExactly("Casa", "Academia").inOrder()
    }

    @Test
    fun `sem favoritos nao ha atalho dinamico`() {
        val result = plan(listOf(trabalho), pinnedIds = emptySet())

        assertThat(result.dynamic).isEmpty()
    }

    @Test
    fun `no maximo quatro por padrao e os que passam do limite ficam de fora`() {
        val many = (1L..6L).map { location(id = it, name = "Local $it", sortOrder = it.toInt(), isFavorite = true) }

        val result = plan(many.reversed(), pinnedIds = emptySet())

        assertThat(result.dynamic.map { it.id }).containsExactly(1L, 2L, 3L, 4L).inOrder()
    }

    @Test
    fun `o limite pode ser menor, por exemplo o do sistema, e nunca fica negativo`() {
        val many = (1L..6L).map { location(id = it, sortOrder = it.toInt(), isFavorite = true) }

        assertThat(plan(many, emptySet(), limit = 2).dynamic.map { it.id }).containsExactly(1L, 2L).inOrder()
        assertThat(plan(many, emptySet(), limit = 0).dynamic).isEmpty()
        assertThat(plan(many, emptySet(), limit = -3).dynamic).isEmpty()
    }

    @Test
    fun `no empate de ordem, o id decide`() {
        val a = location(id = 9, name = "A", sortOrder = 5, isFavorite = true)
        val b = location(id = 4, name = "B", sortOrder = 5, isFavorite = true)

        assertThat(plan(listOf(a, b), emptySet()).dynamic.map { it.name }).containsExactly("B", "A").inOrder()
    }

    @Test
    fun `o atalho fixado de um local que existe e atualizado, favorito ou nao`() {
        val result = plan(listOf(casa, trabalho, academia), pinnedIds = setOf(2L, 3L))

        assertThat(result.pinnedToRefresh.map { it.name }).containsExactly("Trabalho", "Academia").inOrder()
        assertThat(result.pinnedToDisable).isEmpty()
    }

    @Test
    fun `o atalho fixado de um local excluido e desativado`() {
        val result = plan(listOf(casa), pinnedIds = setOf(1L, 7L, 5L))

        assertThat(result.pinnedToRefresh.map { it.id }).containsExactly(1L)
        assertThat(result.pinnedToDisable).containsExactly(5L, 7L).inOrder()
    }

    @Test
    fun `o fixado nao entra no limite dos dinamicos e um favorito fixado aparece nos dois`() {
        val many = (1L..6L).map { location(id = it, sortOrder = it.toInt(), isFavorite = true) }

        val result = plan(many, pinnedIds = setOf(6L, 1L))

        assertThat(result.dynamic.map { it.id }).containsExactly(1L, 2L, 3L, 4L).inOrder()
        assertThat(result.pinnedToRefresh.map { it.id }).containsExactly(1L, 6L).inOrder()
    }

    @Test
    fun `sem locais e sem fixados o plano e vazio`() {
        val result = plan(emptyList(), emptySet())

        assertThat(result.dynamic).isEmpty()
        assertThat(result.pinnedToRefresh).isEmpty()
        assertThat(result.pinnedToDisable).isEmpty()
    }
}
