package com.rodrigoleao.meuslocais.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Paleta base do briefing. Os temas abaixo só combinam estas cores. */
object Palette {
    val DeepBlue = Color(0xFF172B3A)
    val Petrol = Color(0xFF254B59)
    val Green = Color(0xFF4C9B70)
    val Yellow = Color(0xFFF2C66D)
    val Cream = Color(0xFFF4E4BF)
    val Red = Color(0xFFE85D4A)
    val LightBlue = Color(0xFF69B8E8)
    val Brown = Color(0xFF8C6345)

    // Tons derivados, usados para sombras e relevo.
    val NightShadow = Color(0xFF0E1B25)
    val DayPanel = Color(0xFFFFF6DF)
    val DayShadow = Color(0xFFC9B58A)
    val DayBackgroundAlt = Color(0xFFEBD9AE)
    val NightBackgroundAlt = Color(0xFF1D3444)
}

/** Cores semânticas: a UI pede "panel" ou "title", nunca uma cor da paleta diretamente. */
@Immutable
class PixelColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundAlt: Color,
    val sky: Color,
    val panel: Color,
    val panelBorder: Color,
    val panelShadow: Color,
    val slot: Color,
    val slotBorder: Color,
    val inputFill: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val title: Color,
    val accent: Color,
    val onAccent: Color,
    val primary: Color,
    val onPrimary: Color,
    val danger: Color,
    val onDanger: Color,
    /** Vermelho para TEXTO de erro: no tema Dia precisa ser mais escuro para ter contraste no creme. */
    val dangerText: Color,
    /** Barra de navegação: o "console" escuro, igual nos dois temas. */
    val bar: Color,
    val onBar: Color,
    val ground: Color,
)

val NightColors = PixelColors(
    isDark = true,
    background = Palette.DeepBlue,
    backgroundAlt = Palette.NightBackgroundAlt,
    sky = Palette.NightBackgroundAlt,
    panel = Palette.Petrol,
    panelBorder = Palette.Cream,
    panelShadow = Palette.NightShadow,
    slot = Palette.Cream,
    slotBorder = Palette.DeepBlue,
    inputFill = Palette.DeepBlue,
    textPrimary = Palette.Cream,
    textSecondary = Palette.Cream.copy(alpha = 0.72f),
    title = Palette.Yellow,
    accent = Palette.Yellow,
    onAccent = Palette.DeepBlue,
    primary = Palette.Green,
    onPrimary = Palette.DeepBlue,
    danger = Palette.Red,
    onDanger = Palette.DeepBlue,
    dangerText = Palette.Red,
    bar = Palette.Petrol,
    onBar = Palette.Cream,
    ground = Palette.Green,
)

val DayColors = PixelColors(
    isDark = false,
    background = Palette.Cream,
    backgroundAlt = Palette.DayBackgroundAlt,
    sky = Palette.LightBlue,
    panel = Palette.DayPanel,
    panelBorder = Palette.DeepBlue,
    panelShadow = Palette.DayShadow,
    slot = Palette.Cream,
    slotBorder = Palette.DeepBlue,
    inputFill = Color.White,
    textPrimary = Palette.DeepBlue,
    textSecondary = Palette.Petrol,
    title = Palette.Petrol,
    accent = Palette.Yellow,
    onAccent = Palette.DeepBlue,
    primary = Palette.Green,
    onPrimary = Palette.DeepBlue,
    danger = Palette.Red,
    onDanger = Palette.DeepBlue,
    dangerText = Color(0xFF9E3526),
    bar = Palette.Petrol,
    onBar = Palette.Cream,
    ground = Palette.Green,
)
