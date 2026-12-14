package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SpriteArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.domain.model.CityGrowth
import com.rodrigoleao.meuslocais.domain.model.CityPiece
import com.rodrigoleao.meuslocais.domain.model.CityStage

private val DarkGround = Color(0xFF2F6B4C)
private val Road = Color(0xFF254B59)
private val RoadDash = Color(0xFFF4E4BF)

private val EmptyCity = CityGrowth.stageFor(0)

/**
 * Faixa de cenário que ilustra o topo da Home: céu, nuvens à deriva, calçada, estrada tracejada e a
 * cidade do [stage], que ganha uma peça a cada local salvo (ver `CityGrowth`).
 *
 * @param highlight a peça recém-desbloqueada: ela cai do céu em degraus ao aparecer.
 * @param contentDescription descrição para leitores de tela; a faixa é decorativa por dentro.
 *
 * As animações contínuas (nuvens, carros, pessoas) leem seus relógios só na fase de camada,
 * então a faixa não recompõe a cada quadro.
 */
@Composable
fun ScenicBanner(
    modifier: Modifier = Modifier,
    height: Dp = 108.dp,
    stage: CityStage = EmptyCity,
    highlight: CityPiece? = null,
    contentDescription: String? = null,
) {
    val colors = PixelTheme.colors
    val density = LocalDensity.current
    val cloudAlpha = if (colors.isDark) 0.3f else 1f

    val transition = rememberInfiniteTransition(label = "scenery")
    val drift by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(90_000, easing = LinearEasing)), "drift")
    val traffic by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), "traffic")
    val walk by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(40_000, easing = LinearEasing)), "walk")
    val legs by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(640, easing = LinearEasing)), "legs")

    // 0 = peça destacada ainda no céu, 1 = no lugar. Reinicia a cada peça nova.
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(highlight) {
        if (highlight != null) {
            reveal.snapTo(0f)
            reveal.animateTo(1f, tween(700, easing = SteppedEasing))
        }
    }

    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(height).clipToBounds().then(semanticsModifier)) {
        val widthPx = with(density) { maxWidth.toPx() }
        val cloudWidth = 48.dp
        val cloudPx = with(density) { cloudWidth.toPx() }
        val stepPx = with(density) { 3.dp.toPx() }

        Canvas(Modifier.matchParentSize()) {
            drawRect(colors.sky)
            val groundHeight = 30.dp.toPx()
            val groundTop = size.height - groundHeight
            drawRect(colors.ground, Offset(0f, groundTop), Size(size.width, groundHeight))
            drawRect(DarkGround, Offset(0f, groundTop), Size(size.width, 4.dp.toPx()))

            val roadHeight = 12.dp.toPx()
            val roadTop = size.height - roadHeight - 3.dp.toPx()
            drawRect(Road, Offset(0f, roadTop), Size(size.width, roadHeight))
            var x = 6.dp.toPx()
            while (x < size.width) {
                drawRect(RoadDash, Offset(x, roadTop + 4.dp.toPx()), Size(12.dp.toPx(), 3.dp.toPx()))
                x += 28.dp.toPx()
            }
        }

        listOf(0f to 10.dp, 0.55f to 36.dp).forEach { (phase, top) ->
            PixelSprite(
                sprite = SpriteArt.CLOUD,
                width = cloudWidth,
                modifier = Modifier
                    .offset(y = top)
                    .graphicsLayer {
                        val travel = widthPx + cloudPx
                        val position = ((drift + phase) % 1f) * travel - cloudPx
                        translationX = (position / stepPx).toInt() * stepPx // anda em passos de pixel
                        alpha = cloudAlpha
                    },
            )
        }

        CityScene(
            stage = stage,
            highlight = highlight,
            reveal = { reveal.value },
            traffic = { traffic },
            walk = { walk },
            legs = { legs },
        )
    }
}
