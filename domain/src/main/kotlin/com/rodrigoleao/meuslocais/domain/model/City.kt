package com.rodrigoleao.meuslocais.domain.model

/** Os tipos de construção que o cenário da Home pode ganhar. */
enum class CityPieceType { PEDESTRIAN, HOUSE, CAR, LAMP, TOWER }

/**
 * Uma construção do cenário.
 *
 * @property slot qual dos exemplares do [type] (a 1ª pessoa, o 2º carro, o 3º prédio...).
 * @property level só para [CityPieceType.TOWER]: qual andar esta peça acrescenta (1 = térreo).
 */
data class CityPiece(val type: CityPieceType, val slot: Int, val level: Int = 1)

/** O cenário para uma certa quantidade de locais: as primeiras `locations` peças da sequência de crescimento. */
class CityStage internal constructor(
    val locations: Int,
    val pieces: List<CityPiece>,
) {
    /** A peça que o último local salvo acrescentou; `null` com o mapa vazio. */
    val newest: CityPiece? get() = pieces.lastOrNull()

    /** `true` quando todas as peças já foram desbloqueadas: salvar mais locais não muda o cenário. */
    val isComplete: Boolean get() = pieces.size == CityGrowth.MAX_LOCATIONS

    fun count(type: CityPieceType): Int = pieces.count { it.type == type }

    /** Quantos andares o prédio [slot] já tem (0 = ainda não foi construído). */
    fun towerFloors(slot: Int): Int = pieces.count { it.type == CityPieceType.TOWER && it.slot == slot }
}

/**
 * O sistema de crescimento: cada local salvo desbloqueia a **próxima peça** de uma sequência fixa.
 * Quem tem 3 locais vê as 3 primeiras peças; ao excluir um local o cenário encolhe junto, porque ele é
 * sempre calculado a partir da quantidade atual e não guarda nada.
 *
 * A ordem começa pelo que dá vida (uma pessoa, uma casa, um carro), depois o primeiro prédio cresce um
 * andar por vez, e a cidade vai se enchendo de postes, mais gente, mais carros e mais prédios.
 */
object CityGrowth {

    private val sequence: List<CityPiece> = buildList {
        val floors = IntArray(TOWER_SLOTS)
        fun person(slot: Int) = add(CityPiece(CityPieceType.PEDESTRIAN, slot))
        fun house(slot: Int) = add(CityPiece(CityPieceType.HOUSE, slot))
        fun car(slot: Int) = add(CityPiece(CityPieceType.CAR, slot))
        fun lamp(slot: Int) = add(CityPiece(CityPieceType.LAMP, slot))
        fun tower(slot: Int) = add(CityPiece(CityPieceType.TOWER, slot, level = ++floors[slot]))

        person(0)
        house(0)
        car(0)
        tower(0) // térreo
        tower(0)
        lamp(0)
        tower(0)
        person(1)
        car(1)
        tower(0) // 4 andares
        tower(1) // segundo prédio
        house(1)
        tower(1)
        lamp(1)
        tower(1)
        car(2)
        person(2)
        tower(0) // o primeiro prédio chega ao topo
        tower(1)
        tower(2) // terceiro prédio
        tower(2)
        lamp(2)
        tower(1)
        tower(2)
        tower(2)
        tower(2)
    }

    /** Quantos locais completam o cenário. */
    val MAX_LOCATIONS: Int = sequence.size

    /** Máximo de andares de um prédio. */
    const val MAX_FLOORS = 5

    const val TOWER_SLOTS = 3

    /** O cenário para [locations] locais salvos (valores fora de 0..[MAX_LOCATIONS] são ajustados). */
    fun stageFor(locations: Int): CityStage {
        val unlocked = locations.coerceIn(0, MAX_LOCATIONS)
        return CityStage(locations = locations.coerceAtLeast(0), pieces = sequence.take(unlocked))
    }
}
