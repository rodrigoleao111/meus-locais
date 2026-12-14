package com.rodrigoleao.meuslocais.feature.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.LoadingDots
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSprite
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.components.pixelBob
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SpriteArt
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import kotlinx.coroutines.delay

private const val SPLASH_MILLIS = 1_000L

/** Abertura do app: logo, nome, slogan e um "carregando" de três blocos. Dura cerca de 1 segundo. */
@Composable
fun SplashScreen(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PixelTheme.colors
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        delay(SPLASH_MILLIS)
        finished()
    }

    Column(
        modifier = modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        PixelSprite(SpriteArt.LOGO, width = 144.dp, modifier = Modifier.pixelBob(distance = 10.dp))
        PixelText(
            stringResource(R.string.app_name).uppercase(),
            style = PixelTheme.type.title,
            color = colors.title,
            textAlign = TextAlign.Center,
        )
        PixelText(
            stringResource(R.string.slogan),
            style = PixelTheme.type.bodyStrong,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        LoadingDots()
    }
}
