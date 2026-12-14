package com.rodrigoleao.meuslocais.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rodrigoleao.meuslocais.R

/** Press Start 2P (SIL OFL 1.1). Só para títulos, botões e destaques curtos. */
val PixelFont = FontFamily(Font(R.font.press_start_2p))

/** Fonte do sistema: textos, formulários e endereços ficam legíveis em telas pequenas. */
private val BodyFont = FontFamily.SansSerif

@Immutable
class PixelTypography(
    /** Título de tela e logo. */
    val title: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 15.sp, lineHeight = 24.sp),
    /** Subtítulos e rótulos de campo. */
    val heading: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 11.sp, lineHeight = 18.sp),
    /** Texto de botões. */
    val button: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 11.sp, lineHeight = 16.sp),
    val body: TextStyle = TextStyle(fontFamily = BodyFont, fontSize = 15.sp, lineHeight = 22.sp),
    val bodyStrong: TextStyle = TextStyle(fontFamily = BodyFont, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
    val small: TextStyle = TextStyle(fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 18.sp),
    val smallStrong: TextStyle = TextStyle(fontFamily = BodyFont, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
)
