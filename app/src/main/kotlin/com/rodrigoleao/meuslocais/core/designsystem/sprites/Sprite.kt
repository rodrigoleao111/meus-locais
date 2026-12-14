package com.rodrigoleao.meuslocais.core.designsystem.sprites

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Um desenho pixel art. É definido como uma grade de caracteres (ver [SpriteArt]) e vira um
 * bitmap uma única vez, na primeira vez em que é desenhado. Ampliar com filtro "nearest" mantém
 * cada pixel nítido, então nenhum asset de imagem é necessário.
 */
class Sprite internal constructor(
    val width: Int,
    val height: Int,
    private val argb: IntArray,
) {
    val bitmap: ImageBitmap by lazy {
        Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /**
     * Cópia deste desenho com cores trocadas: cada par é "cor da paleta" → "cor da paleta", todos de uma
     * vez (`'R' to 'B', 'B' to 'R'` troca as duas). Serve para fazer variações (carro azul, casa amarela)
     * sem redesenhar.
     */
    fun recolored(vararg swaps: Pair<Char, Char>): Sprite {
        val colorMap = swaps.associate { (from, to) ->
            SPRITE_PALETTE.getValue(from) to SPRITE_PALETTE.getValue(to)
        }
        return Sprite(width, height, IntArray(argb.size) { colorMap[argb[it]] ?: argb[it] })
    }
}

/**
 * Paleta do app, indexada pelo caractere usado na arte.
 * O `tools/sprite_preview.py` lê estas linhas para renderizar a folha de contato: mantenha o formato.
 */
internal val SPRITE_PALETTE: Map<Char, Int> = mapOf(
    'K' to 0xFF172B3A.toInt(), // azul escuro (contorno)
    'P' to 0xFF254B59.toInt(), // azul petróleo
    'G' to 0xFF4C9B70.toInt(), // verde
    'g' to 0xFF2F6B4C.toInt(), // verde escuro
    'Y' to 0xFFF2C66D.toInt(), // amarelo
    'y' to 0xFFC99A45.toInt(), // amarelo escuro
    'C' to 0xFFF4E4BF.toInt(), // creme
    'c' to 0xFFC9B58A.toInt(), // creme escuro (sombra)
    'R' to 0xFFE85D4A.toInt(), // vermelho
    'r' to 0xFFB3412F.toInt(), // vermelho escuro
    'B' to 0xFF69B8E8.toInt(), // azul claro
    'b' to 0xFF3F8DBF.toInt(), // azul claro escuro
    'N' to 0xFF8C6345.toInt(), // marrom
    'n' to 0xFF5E402B.toInt(), // marrom escuro
    'W' to 0xFFFFFFFF.toInt(), // brilho
)

private const val TRANSPARENT_CHAR = '.'

/** Sprite colorido: cada caractere é uma cor da [SPRITE_PALETTE]; `.` é transparente. */
internal fun sprite(art: String): Sprite = parse(art, name = "sprite") { char ->
    SPRITE_PALETTE[char] ?: error("Caractere '$char' não existe na paleta")
}

/** Glifo de interface: `#` é branco e o resto transparente; a cor final vem do `tint` ao desenhar. */
internal fun glyph(art: String): Sprite = parse(art, name = "glyph") { char ->
    if (char == '#') 0xFFFFFFFF.toInt() else error("Caractere '$char' inválido em glifo")
}

private fun parse(art: String, name: String, colorOf: (Char) -> Int): Sprite {
    val rows = art.trimIndent().lines().map { it.trim() }.filter { it.isNotEmpty() }
    require(rows.isNotEmpty()) { "$name vazio" }
    val width = rows.first().length
    rows.forEachIndexed { index, row ->
        require(row.length == width) { "$name: a linha $index tem ${row.length} colunas, esperado $width" }
    }
    val pixels = IntArray(width * rows.size)
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, char ->
            pixels[y * width + x] = if (char == TRANSPARENT_CHAR) 0 else colorOf(char)
        }
    }
    return Sprite(width, rows.size, pixels)
}
