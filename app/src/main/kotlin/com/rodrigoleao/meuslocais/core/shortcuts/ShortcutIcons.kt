package com.rodrigoleao.meuslocais.core.shortcuts

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog

/**
 * Desenha o ícone de um local para o atalho do launcher: o mesmo sprite do card, sobre o creme do
 * "encaixe" de ícone do app, ampliado por um fator inteiro (sem suavização) como em todo o design system.
 *
 * O resultado é um ícone adaptativo: o launcher recorta no formato que quiser (círculo, quadrado
 * arredondado...), então o sprite fica dentro da área segura, no centro.
 *
 * O sistema reduz, com suavização, qualquer bitmap maior do que aceita, e isso borraria o pixel art.
 * Por isso o desenho já sai no tamanho máximo do aparelho para ícones adaptativos (o limite dos ícones
 * comuns vezes [ADAPTIVE_FACTOR]) e nunca é reduzido.
 */
internal object ShortcutIcons {

    /** Fundo creme, o mesmo que o "encaixe" dos ícones nos cards (`PixelColors.slot`). */
    const val BACKGROUND = 0xFFF4E4BF.toInt()

    /** Quanto um ícone adaptativo pode ser maior que um comum: a margem extra de 25% de cada lado. */
    private const val ADAPTIVE_FACTOR = 1.5f

    /** Fração do lado ocupada pelo sprite: cabe na área segura do ícone adaptativo (66 de 108dp = 61%). */
    private const val SPRITE_FRACTION = 0.59f

    fun of(context: Context, iconId: String): IconCompat =
        IconCompat.createWithAdaptiveBitmap(bitmap(sizePx(context), iconId))

    /** Lado do bitmap, em pixels, para este aparelho. */
    fun sizePx(context: Context): Int = (ShortcutManagerCompat.getIconMaxWidth(context) * ADAPTIVE_FACTOR).toInt()

    fun bitmap(sizePx: Int, iconId: String): Bitmap {
        val sprite = IconCatalog.optionFor(iconId).sprite
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(BACKGROUND)

        val scale = (sizePx * SPRITE_FRACTION / sprite.width).toInt().coerceAtLeast(1)
        val width = sprite.width * scale
        val height = sprite.height * scale
        val left = (sizePx - width) / 2
        val top = (sizePx - height) / 2
        // Sem filtro: cada pixel do desenho vira um quadrado nítido.
        val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
        canvas.drawBitmap(
            sprite.bitmap.asAndroidBitmap(),
            Rect(0, 0, sprite.width, sprite.height),
            Rect(left, top, left + width, top + height),
            paint,
        )
        return output
    }
}
