package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import kotlinx.coroutines.delay

/**
 * Sobe e desce em "degraus" (poucos quadros), como um sprite de jogo antigo.
 * Lê a animação só na fase de camada, então não recompõe nada a cada quadro.
 */
@Composable
fun Modifier.pixelBob(distance: Dp = 8.dp, periodMillis: Int = 1400): Modifier {
    val transition = rememberInfiniteTransition(label = "bob")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = SteppedEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val distancePx = with(LocalDensity.current) { distance.toPx() }
    return graphicsLayer { translationY = -progress * distancePx }
}

/** Três blocos que acendem em sequência: o "carregando" da abertura. */
@Composable
fun LoadingDots(modifier: Modifier = Modifier) {
    val colors = PixelTheme.colors
    var lit by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(260)
            lit = (lit + 1) % 4
        }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(12.dp)
                    .background(if (index < lit) colors.accent else colors.textSecondary.copy(alpha = 0.35f)),
            )
        }
    }
}
