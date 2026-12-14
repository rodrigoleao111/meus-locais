package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SceneArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.Sprite
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SpriteArt
import com.rodrigoleao.meuslocais.domain.model.CityPiece
import com.rodrigoleao.meuslocais.domain.model.CityPieceType
import com.rodrigoleao.meuslocais.domain.model.CityStage

/** Tamanho de um "pixel" de arte no cenário. Todas as peças usam o mesmo, para a cidade parecer uma só imagem. */
private val Pixel = 3.dp

/** O terreno é dividido em lotes iguais; cada prédio, casa ou pinheiro ocupa um. */
private const val LotCount = 7

/** Distância do pé das construções até a borda de baixo da faixa (fica logo acima da calçada). */
private val LotFeet = 20.dp

/** Distância do pé de pessoas e postes até a borda de baixo: a calçada, entre os lotes e a rua. */
private val SidewalkFeet = 16.dp

/** Distância das rodas dos carros até a borda de baixo: dentro da rua. */
private val CarFeet = 4.dp

/** Quanto a peça recém-desbloqueada cai até chegar ao seu lugar. */
private val DropHeight = 48.dp

// Qual lote cada peça ocupa. Os lotes 0 e 6 ficam sempre de pinheiros; os lotes 1 e 5 começam como
// pinheiros e viram prédio e casa quando ganham dono (ver `LotContent`).
private val TowerLots = listOf(2, 4, 1)
private val HouseLots = listOf(3, 5)
private val PineLots = setOf(0, 1, 5, 6)

/** Posição dos postes, como fração da largura: entre os lotes. */
private val LampPositions = listOf(4f / 7, 2f / 7, 6f / 7)

/** Onde cada pessoa/carro estará quando o cenário aparece (fração do percurso), para não nascerem juntos. */
private val PedestrianPhases = listOf(0.12f, 0.62f, 0.37f)
private val CarPhases = listOf(0.30f, 0.63f, 0.96f)

/** Um dos pedestres anda para o outro lado, para a calçada não parecer uma esteira. */
private const val LeftwardPedestrian = 1

/**
 * As construções do [stage] dentro da faixa do cenário. Pessoas e carros se movem com os relógios
 * [walk], [traffic] e [legs] (valores de 0 a 1 lidos só na fase de camada, sem recompor).
 * A peça [highlight] cai do céu em degraus conforme [reveal] vai de 0 a 1.
 */
@Composable
internal fun BoxWithConstraintsScope.CityScene(
    stage: CityStage,
    highlight: CityPiece?,
    reveal: () -> Float,
    traffic: () -> Float,
    walk: () -> Float,
    legs: () -> Float,
) {
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.toPx() }
    val lotWidth = maxWidth / LotCount

    // Lotes: pinheiros, casas e prédios, atrás de todo o resto.
    for (lot in 0 until LotCount) {
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = lotWidth * lot, y = -LotFeet)
                .width(lotWidth)
                .wrapContentWidth(Alignment.CenterHorizontally, unbounded = true),
        ) {
            LotContent(lot, stage, highlight, reveal)
        }
    }

    // Postes de luz, na calçada.
    for (slot in 0 until stage.count(CityPieceType.LAMP)) {
        val sprite = SceneArt.LAMP
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = maxWidth * LampPositions[slot] - Pixel * sprite.width / 2, y = -SidewalkFeet)
                .dropIn(highlight == CityPiece(CityPieceType.LAMP, slot), reveal),
        ) {
            ScenePixel(sprite)
        }
    }

    for (slot in 0 until stage.count(CityPieceType.PEDESTRIAN)) {
        Pedestrian(slot, widthPx, highlight, reveal, walk, legs)
    }

    // Carros por último: passam na frente de tudo.
    for (slot in 0 until stage.count(CityPieceType.CAR)) {
        Car(slot, widthPx, highlight, reveal, traffic)
    }
}

@Composable
private fun LotContent(lot: Int, stage: CityStage, highlight: CityPiece?, reveal: () -> Float) {
    val tower = TowerLots.indexOf(lot)
    val house = HouseLots.indexOf(lot)
    when {
        tower >= 0 && stage.towerFloors(tower) > 0 -> Tower(tower, stage.towerFloors(tower), highlight, reveal)
        house >= 0 && house < stage.count(CityPieceType.HOUSE) -> {
            val piece = CityPiece(CityPieceType.HOUSE, house)
            ScenePixel(SceneArt.houses[house], Modifier.dropIn(highlight == piece, reveal))
        }
        lot in PineLots -> ScenePixel(SpriteArt.PINE)
    }
}

/** Telhado em cima, um andar por peça desbloqueada e o térreo com a porta embaixo. */
@Composable
private fun Tower(slot: Int, floors: Int, highlight: CityPiece?, reveal: () -> Float) {
    val art = SceneArt.towers[slot]
    fun isNewest(level: Int) = highlight == CityPiece(CityPieceType.TOWER, slot, level)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // O telhado cai junto com o andar novo, como se fosse um bloco só.
        ScenePixel(art.roof, Modifier.dropIn(isNewest(floors), reveal))
        for (level in floors downTo 1) {
            ScenePixel(if (level == 1) art.base else art.floor, Modifier.dropIn(isNewest(level), reveal))
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.Pedestrian(
    slot: Int,
    widthPx: Float,
    highlight: CityPiece?,
    reveal: () -> Float,
    walk: () -> Float,
    legs: () -> Float,
) {
    val (step, stride) = SceneArt.people[slot]
    val leftward = slot == LeftwardPedestrian
    val spritePx = with(LocalDensity.current) { (Pixel * step.width).toPx() }

    Box(
        Modifier
            .align(Alignment.BottomStart)
            .offset(y = -SidewalkFeet)
            .graphicsLayer {
                val travel = widthPx + 2 * spritePx
                val progress = (walk() + PedestrianPhases[slot]) % 1f
                val position = (if (leftward) 1f - progress else progress) * travel - spritePx
                translationX = steppedTo(position)
                scaleX = if (leftward) -1f else 1f
            }
            .dropIn(highlight == CityPiece(CityPieceType.PEDESTRIAN, slot), reveal),
    ) {
        // Dois quadros sobrepostos; a cada meio ciclo um deles some e o outro aparece.
        ScenePixel(step, Modifier.graphicsLayer { alpha = if (legs() < 0.5f) 1f else 0f })
        ScenePixel(stride, Modifier.graphicsLayer { alpha = if (legs() >= 0.5f) 1f else 0f })
    }
}

@Composable
private fun BoxWithConstraintsScope.Car(
    slot: Int,
    widthPx: Float,
    highlight: CityPiece?,
    reveal: () -> Float,
    traffic: () -> Float,
) {
    val sprite = SceneArt.cars[slot]
    val spritePx = with(LocalDensity.current) { (Pixel * sprite.width).toPx() }

    Box(
        Modifier
            .align(Alignment.BottomStart)
            .offset(y = -CarFeet)
            .graphicsLayer {
                val travel = widthPx + 2 * spritePx
                translationX = steppedTo(((traffic() + CarPhases[slot]) % 1f) * travel - spritePx)
            }
            .dropIn(highlight == CityPiece(CityPieceType.CAR, slot), reveal),
    ) {
        ScenePixel(sprite)
    }
}

@Composable
private fun ScenePixel(sprite: Sprite, modifier: Modifier = Modifier) {
    PixelSprite(sprite, width = Pixel * sprite.width, modifier = modifier)
}

/** Move em passos de um "pixel" do cenário, como o resto da arte. */
private fun GraphicsLayerScope.steppedTo(position: Float): Float {
    val step = Pixel.toPx()
    return (position / step).toInt() * step
}

/** A peça destacada começa invisível acima do lugar e desce em degraus até [reveal] chegar a 1. */
private fun Modifier.dropIn(active: Boolean, reveal: () -> Float): Modifier =
    if (!active) {
        this
    } else {
        graphicsLayer {
            val progress = reveal()
            translationY = -(1f - progress) * DropHeight.toPx()
            alpha = if (progress <= 0f) 0f else 1f
        }
    }
