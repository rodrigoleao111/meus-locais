package com.rodrigoleao.meuslocais.core.designsystem.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.rodrigoleao.meuslocais.domain.model.ThemeMode

private val LocalPixelColors = staticCompositionLocalOf { NightColors }
private val LocalPixelTypography = staticCompositionLocalOf { PixelTypography() }

/** Acesso ao tema atual: `PixelTheme.colors.panel`, `PixelTheme.type.title`... */
object PixelTheme {
    val colors: PixelColors
        @Composable @ReadOnlyComposable get() = LocalPixelColors.current

    val type: PixelTypography
        @Composable @ReadOnlyComposable get() = LocalPixelTypography.current
}

@Composable
fun MeusLocaisTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val colors = if (mode == ThemeMode.NIGHT) NightColors else DayColors
    val typography = PixelTypography()

    // Ícones da barra de status/navegação claros no tema escuro e escuros no tema claro.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !colors.isDark
            controller.isAppearanceLightNavigationBars = !colors.isDark
        }
    }

    CompositionLocalProvider(
        LocalPixelColors provides colors,
        LocalPixelTypography provides typography,
        content = content,
    )
}
