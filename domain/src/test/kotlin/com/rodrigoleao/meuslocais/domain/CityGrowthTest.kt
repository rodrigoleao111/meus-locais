package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.model.CityGrowth
import com.rodrigoleao.meuslocais.domain.model.CityPiece
import com.rodrigoleao.meuslocais.domain.model.CityPieceType
import org.junit.Test

class CityGrowthTest {

    private val full = CityGrowth.stageFor(CityGrowth.MAX_LOCATIONS)

    @Test
    fun `sem locais o cenario esta vazio`() {
        val stage = CityGrowth.stageFor(0)

        assertThat(stage.pieces).isEmpty()
        assertThat(stage.newest).isNull()
        assertThat(stage.isComplete).isFalse()
    }

    @Test
    fun `os primeiros locais desbloqueiam pessoa casa carro e o predio comeca a subir`() {
        val types = (1..5).map { CityGrowth.stageFor(it).newest }

        assertThat(types).containsExactly(
            CityPiece(CityPieceType.PEDESTRIAN, slot = 0),
            CityPiece(CityPieceType.HOUSE, slot = 0),
            CityPiece(CityPieceType.CAR, slot = 0),
            CityPiece(CityPieceType.TOWER, slot = 0, level = 1),
            CityPiece(CityPieceType.TOWER, slot = 0, level = 2),
        ).inOrder()
    }

    @Test
    fun `cada local novo acrescenta exatamente uma peca`() {
        for (n in 1..CityGrowth.MAX_LOCATIONS) {
            val before = CityGrowth.stageFor(n - 1).pieces
            val after = CityGrowth.stageFor(n).pieces

            assertThat(after).hasSize(n)
            assertThat(after.take(n - 1)).isEqualTo(before)
        }
    }

    @Test
    fun `excluir locais encolhe o cenario ate a mesma versao de antes`() {
        assertThat(CityGrowth.stageFor(4).pieces).isEqualTo(CityGrowth.stageFor(7).pieces.take(4))
    }

    @Test
    fun `o predio ganha um andar por vez a partir do terreo`() {
        for (slot in 0 until CityGrowth.TOWER_SLOTS) {
            val levels = full.pieces
                .filter { it.type == CityPieceType.TOWER && it.slot == slot }
                .map { it.level }

            assertThat(levels).containsExactly(1, 2, 3, 4, 5).inOrder()
        }
    }

    @Test
    fun `nenhum predio passa do limite de andares`() {
        for (slot in 0 until CityGrowth.TOWER_SLOTS) {
            assertThat(full.towerFloors(slot)).isEqualTo(CityGrowth.MAX_FLOORS)
        }
    }

    @Test
    fun `o segundo predio so comeca depois que o primeiro ja tem alguns andares`() {
        val firstOfSecond = full.pieces.indexOfFirst { it.type == CityPieceType.TOWER && it.slot == 1 }

        assertThat(CityGrowth.stageFor(firstOfSecond).towerFloors(0)).isAtLeast(4)
    }

    @Test
    fun `nao ha pecas repetidas`() {
        assertThat(full.pieces).containsNoDuplicates()
    }

    @Test
    fun `a cidade completa tem as quantidades esperadas`() {
        assertThat(full.count(CityPieceType.PEDESTRIAN)).isEqualTo(3)
        assertThat(full.count(CityPieceType.CAR)).isEqualTo(3)
        assertThat(full.count(CityPieceType.HOUSE)).isEqualTo(2)
        assertThat(full.count(CityPieceType.LAMP)).isEqualTo(3)
        assertThat(full.count(CityPieceType.TOWER)).isEqualTo(CityGrowth.TOWER_SLOTS * CityGrowth.MAX_FLOORS)
        assertThat(full.isComplete).isTrue()
    }

    @Test
    fun `passar do maximo nao muda mais o cenario mas guarda a quantidade`() {
        val over = CityGrowth.stageFor(CityGrowth.MAX_LOCATIONS + 10)

        assertThat(over.pieces).isEqualTo(full.pieces)
        assertThat(over.locations).isEqualTo(CityGrowth.MAX_LOCATIONS + 10)
        assertThat(over.isComplete).isTrue()
    }

    @Test
    fun `quantidade negativa vira cenario vazio`() {
        assertThat(CityGrowth.stageFor(-3).pieces).isEmpty()
        assertThat(CityGrowth.stageFor(-3).locations).isEqualTo(0)
    }

    @Test
    fun `o predio de um slot nao construido tem zero andares`() {
        assertThat(CityGrowth.stageFor(2).towerFloors(0)).isEqualTo(0)
    }
}
