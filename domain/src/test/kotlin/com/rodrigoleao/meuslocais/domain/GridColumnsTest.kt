package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.usecase.ObserveGridColumnsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.SetGridColumnsUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GridColumnsTest {

    @Test
    fun `as opcoes sao duas tres e quatro colunas`() {
        assertThat(GridColumns.entries.map { it.count }).containsExactly(2, 3, 4).inOrder()
    }

    @Test
    fun `o padrao e duas colunas`() {
        assertThat(GridColumns.DEFAULT.count).isEqualTo(2)
    }

    @Test
    fun `o numero guardado volta para a mesma opcao`() {
        GridColumns.entries.forEach { option ->
            assertThat(GridColumns.fromCount(option.count)).isEqualTo(option)
        }
    }

    @Test
    fun `numero ausente ou fora das opcoes volta ao padrao`() {
        listOf(null, 0, 1, 5, 12, -3).forEach { stored ->
            assertThat(GridColumns.fromCount(stored)).isEqualTo(GridColumns.DEFAULT)
        }
    }

    @Test
    fun `escolher as colunas grava e quem observa recebe a escolha`() = runTest {
        val settings = FakeSettingsRepository()
        val observe = ObserveGridColumnsUseCase(settings)
        assertThat(observe().first()).isEqualTo(GridColumns.TWO)

        SetGridColumnsUseCase(settings)(GridColumns.FOUR)

        assertThat(observe().first()).isEqualTo(GridColumns.FOUR)
    }
}
