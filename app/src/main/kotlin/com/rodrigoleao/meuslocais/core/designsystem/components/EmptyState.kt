package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SpriteArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

/** Estado vazio padrão: ilustração, título, texto e (opcionalmente) um botão de ação. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    illustration: @Composable () -> Unit,
) {
    val colors = PixelTheme.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        illustration()
        PixelText(title.uppercase(), style = PixelTheme.type.heading, color = colors.title, textAlign = TextAlign.Center)
        PixelText(message, style = PixelTheme.type.body, color = colors.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            PixelButton(label = actionLabel, onClick = onAction, style = PixelButtonStyle.Accent, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Ilustração do mapa vazio: o logo (mapa com pin) balançando entre nuvens. */
@Composable
fun EmptyMapIllustration(modifier: Modifier = Modifier) {
    val cloudAlpha = if (PixelTheme.colors.isDark) 0.3f else 1f
    Box(modifier.size(width = 240.dp, height = 200.dp)) {
        PixelSprite(
            SpriteArt.CLOUD,
            width = 56.dp,
            modifier = Modifier.align(Alignment.TopStart).offset(y = 14.dp).alpha(cloudAlpha),
        )
        PixelSprite(
            SpriteArt.CLOUD,
            width = 40.dp,
            modifier = Modifier.align(Alignment.TopEnd).offset(y = 40.dp).alpha(cloudAlpha),
        )
        PixelSprite(
            SpriteArt.LOGO,
            width = 168.dp,
            modifier = Modifier.align(Alignment.Center).offset(y = 6.dp).pixelBob(),
        )
        PixelSprite(SpriteArt.SPARKLE, width = 20.dp, modifier = Modifier.align(Alignment.TopEnd).offset(x = (-30).dp, y = 8.dp))
        PixelSprite(SpriteArt.SPARKLE, width = 15.dp, modifier = Modifier.align(Alignment.BottomStart).offset(x = 16.dp, y = (-24).dp))
    }
}

/** Ilustração dos favoritos vazios: uma estrela grande com brilhos. */
@Composable
fun EmptyStarIllustration(modifier: Modifier = Modifier) {
    val colors = PixelTheme.colors
    Box(modifier.size(width = 200.dp, height = 150.dp)) {
        PixelSprite(
            GlyphArt.STAR_OUTLINE,
            width = 117.dp,
            tint = colors.accent,
            modifier = Modifier.align(Alignment.Center).pixelBob(),
        )
        PixelSprite(SpriteArt.SPARKLE, width = 20.dp, modifier = Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = 8.dp))
        PixelSprite(SpriteArt.SPARKLE, width = 15.dp, modifier = Modifier.align(Alignment.BottomStart).offset(x = 24.dp, y = (-14).dp))
    }
}
