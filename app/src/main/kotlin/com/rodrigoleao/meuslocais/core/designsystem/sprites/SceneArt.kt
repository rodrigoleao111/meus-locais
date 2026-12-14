package com.rodrigoleao.meuslocais.core.designsystem.sprites

/*
 * Peças do cenário da Home, que crescem a cada local salvo (ver CityGrowth no :domain).
 * Mesmas regras do SpriteArt: todas as linhas do mesmo tamanho, `.` é transparente, e
 * `python tools/sprite_preview.py` mostra a arte. As variações de cor saem de `recolored`.
 */
internal object SceneArt {

    /** Pessoa andando, com as pernas afastadas (5x9). */
    val PERSON_STEP = sprite(
        """
        .nnn.
        .CCC.
        .CCC.
        .RRR.
        RRRRR
        .RRR.
        .PPP.
        .P.P.
        .K.K.
        """,
    )

    /** A mesma pessoa no meio da passada (5x9). */
    val PERSON_STRIDE = sprite(
        """
        .nnn.
        .CCC.
        .CCC.
        .RRR.
        RRRRR
        .RRR.
        .PPP.
        P...P
        K...K
        """,
    )

    /** Carro de lado, indo para a direita (12x6). */
    val CAR = sprite(
        """
        ...RRRRRR...
        ..RBBRRBBR..
        RRRRRRRRRRRY
        RRRRRRRRRRRR
        rKKKrrrrKKKr
        .KKK....KKK.
        """,
    )

    /** Casa (14x10). */
    val HOUSE = sprite(
        """
        ......RR......
        ....RRRRRR....
        ..RRRRRRRRRR..
        RRRRRRRRRRRRRR
        rrrrrrrrrrrrrr
        .CCCCCCCCCCCc.
        .CBBCCCCCBBCc.
        .CBBCCNNCBBCc.
        .CCCCCNNCCCCc.
        .CCCCCNNCCCCc.
        """,
    )

    /** Telhado do prédio (10x2). Fica um pixel mais largo que os andares. */
    val TOWER_ROOF = sprite(
        """
        nnnnnnnnnn
        .nnnnnnnn.
        """,
    )

    /** Um andar do prédio (8x4). */
    val TOWER_FLOOR = sprite(
        """
        CCCCCCCc
        CBBCBBCc
        CBBCBBCc
        CCCCCCCc
        """,
    )

    /** O térreo do prédio, com a porta (8x4). */
    val TOWER_BASE = sprite(
        """
        CCCCCCCc
        CBBnnBBc
        CBBnnBBc
        CCCnnCCc
        """,
    )

    /** Poste de luz (3x8). */
    val LAMP = sprite(
        """
        YYY
        .K.
        .K.
        .K.
        .K.
        .K.
        .K.
        .K.
        """,
    )

    // --- Variações usadas pelo cenário, indexadas pelo `slot` da peça ---

    /** Pessoas: camisa vermelha, azul e verde. Cada uma com seus dois quadros de passada. */
    val people: List<Pair<Sprite, Sprite>> = listOf(
        PERSON_STEP to PERSON_STRIDE,
        PERSON_STEP.recolored('R' to 'b') to PERSON_STRIDE.recolored('R' to 'b'),
        PERSON_STEP.recolored('R' to 'G', 'n' to 'y') to PERSON_STRIDE.recolored('R' to 'G', 'n' to 'y'),
    )

    /** Carros: vermelho, azul e amarelo. */
    val cars: List<Sprite> = listOf(
        CAR,
        CAR.recolored('R' to 'b', 'r' to 'K', 'B' to 'C'),
        CAR.recolored('R' to 'Y', 'r' to 'y', 'B' to 'C'),
    )

    /** Casas: telhado vermelho com paredes creme, e telhado azul com paredes amarelas. */
    val houses: List<Sprite> = listOf(
        HOUSE,
        HOUSE.recolored('R' to 'b', 'r' to 'P', 'C' to 'Y', 'c' to 'y', 'B' to 'C'),
    )

    /** As três partes de um prédio. */
    class Tower(val roof: Sprite, val floor: Sprite, val base: Sprite)

    /**
     * Prédios: creme com janelas azuis, marrom com janelas amarelas, e tijolo vermelho com janelas amarelas.
     * Os telhados são claros o bastante para aparecer contra o céu da noite.
     */
    val towers: List<Tower> = listOf(
        Tower(TOWER_ROOF, TOWER_FLOOR, TOWER_BASE),
        Tower(
            roof = TOWER_ROOF.recolored('n' to 'y'),
            floor = TOWER_FLOOR.recolored('C' to 'N', 'c' to 'n', 'B' to 'Y'),
            base = TOWER_BASE.recolored('C' to 'N', 'c' to 'n', 'n' to 'K', 'B' to 'Y'),
        ),
        Tower(
            roof = TOWER_ROOF.recolored('n' to 'r'),
            floor = TOWER_FLOOR.recolored('C' to 'R', 'c' to 'r', 'B' to 'Y'),
            base = TOWER_BASE.recolored('C' to 'R', 'c' to 'r', 'B' to 'Y'),
        ),
    )
}
