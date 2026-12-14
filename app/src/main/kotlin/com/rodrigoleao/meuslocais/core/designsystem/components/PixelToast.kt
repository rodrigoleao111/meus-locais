package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SpriteArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import kotlinx.coroutines.delay

enum class ToastKind {
    /** Aviso neutro. */
    Info,

    /** Conquista: moeda girando e brilhos (ex.: "Novo destino desbloqueado!"). */
    Reward,

    /** Algo deu errado. */
    Error,
}

class ToastMessage(val text: String, val kind: ToastKind)

/** Estado de um aviso temporário. Um aviso novo substitui o que estiver na tela. */
@Stable
class PixelToastState {
    var current: ToastMessage? by mutableStateOf(null)
        private set

    fun show(text: String, kind: ToastKind = ToastKind.Info) {
        current = ToastMessage(text, kind)
    }

    internal fun dismiss(message: ToastMessage) {
        if (current === message) current = null
    }
}

@Composable
fun rememberPixelToastState(): PixelToastState = remember { PixelToastState() }

/** Movimento "em degraus", como nos jogos antigos: só alguns quadros intermediários. */
val SteppedEasing = Easing { fraction -> (fraction * 5).toInt() / 5f }

/** Mostra o aviso no topo da tela, abaixo da barra de status. Coloque no fim de um `Box` de tela cheia. */
@Composable
fun PixelToastHost(state: PixelToastState, modifier: Modifier = Modifier) {
    val message = state.current
    var last by remember { mutableStateOf(message) }
    LaunchedEffect(message) {
        if (message != null) {
            last = message
            delay(if (message.kind == ToastKind.Reward) 2200L else 2800L)
            state.dismiss(message)
        }
    }

    val shown = message ?: last
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        enter = slideInVertically(tween(300, easing = SteppedEasing)) { -it } + fadeIn(tween(150)),
        exit = slideOutVertically(tween(300, easing = SteppedEasing)) { -it } + fadeOut(tween(200)),
    ) {
        if (shown != null) ToastContent(shown)
    }
}

@Composable
private fun ToastContent(message: ToastMessage) {
    val colors = PixelTheme.colors
    val (fill, textColor) = when (message.kind) {
        ToastKind.Reward -> colors.accent to colors.onAccent
        ToastKind.Error -> colors.danger to colors.onDanger
        ToastKind.Info -> colors.panel to colors.textPrimary
    }

    PixelSurface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        fill = fill,
        border = colors.panelBorder,
        shadow = colors.panelShadow,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when (message.kind) {
                ToastKind.Reward -> SpinningCoin()
                ToastKind.Error -> PixelSprite(GlyphArt.WARNING, width = 20.dp, tint = textColor)
                ToastKind.Info -> PixelSprite(GlyphArt.INFO, width = 20.dp, tint = colors.accent)
            }
            if (message.kind == ToastKind.Reward) {
                PixelText(message.text.uppercase(), style = PixelTheme.type.heading, color = textColor, modifier = Modifier.weight(1f))
            } else {
                PixelText(message.text, style = PixelTheme.type.bodyStrong, color = textColor, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Moeda que alterna entre de frente e de lado, com brilhos piscando. Só anima enquanto está na tela. */
@Composable
private fun SpinningCoin() {
    var side by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(220)
            side = !side
        }
    }
    Box(Modifier.size(width = 44.dp, height = 40.dp)) {
        PixelSprite(
            sprite = if (side) SpriteArt.COIN_SIDE else SpriteArt.COIN_FACE,
            width = 32.dp,
            modifier = Modifier.align(Alignment.Center),
        )
        PixelSprite(SpriteArt.SPARKLE, width = 10.dp, modifier = Modifier.align(Alignment.TopEnd).offset(y = if (side) 2.dp else 0.dp))
        PixelSprite(SpriteArt.SPARKLE, width = 10.dp, modifier = Modifier.align(Alignment.BottomStart).offset(y = if (side) 0.dp else (-2).dp))
    }
}
