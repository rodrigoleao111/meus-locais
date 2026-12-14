package com.rodrigoleao.meuslocais.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.rodrigoleao.meuslocais.R

/**
 * Press Start 2P (SIL OFL 1.1): a única fonte do app, de títulos a formulários.
 *
 * É monoespaçada (cada caractere ocupa 1em) e tem um só peso, sem negrito. Por isso os estilos "strong" não
 * usam `FontWeight`, que viraria negrito sintético borrado: eles ficam um degrau acima em tamanho.
 */
val PixelFont = FontFamily(Font(R.font.press_start_2p))

@Immutable
class PixelTypography(
    /** Título de tela e logo. */
    val title: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 15.sp, lineHeight = 24.sp),
    /** Subtítulos e rótulos de campo. */
    val heading: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 11.sp, lineHeight = 18.sp),
    /** Texto de botões. */
    val button: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 11.sp, lineHeight = 16.sp),
    /** Textos corridos, campos de formulário e mensagens. */
    val body: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 10.sp, lineHeight = 18.sp),
    /** Nomes, rótulos de linha e avisos: o corpo um degrau acima. */
    val bodyStrong: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 11.sp, lineHeight = 18.sp),
    /** Dicas, contadores e legendas. 8sp é o tamanho nativo da fonte (8 pixels de altura). */
    val small: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 8.sp, lineHeight = 14.sp),
    /** Rótulos da barra de navegação. */
    val smallStrong: TextStyle = TextStyle(fontFamily = PixelFont, fontSize = 9.sp, lineHeight = 14.sp),
)
