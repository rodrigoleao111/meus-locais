package com.rodrigoleao.meuslocais.core.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.theme.Palette
import kotlin.math.roundToInt

/**
 * Desenha os cards do widget como imagens. Um widget só aceita as views básicas do `RemoteViews`, que não
 * usam a fonte nem o desenho pixel do app; como imagem, o card sai igual ao da grade: o sprite do local sobre
 * o creme, com a borda amarela dos favoritos e o nome na Press Start 2P.
 *
 * Tudo é medido em dp e convertido pela [density] do aparelho. O sprite e a fonte são ampliados por fator
 * inteiro (a fonte é de 8 px por caractere), sem suavização, para ficarem nítidos.
 */
internal object WidgetCards {

    private const val SPRITE_DP = 40
    private const val TEXT_DP = 7

    /** Cada card ocupa [WidgetGrid.CELL_WIDTH_DP] x [WidgetGrid.CELL_HEIGHT_DP] menos esta folga de cada lado. */
    private const val GAP_DP = 1
    private const val BORDER_DP = 2
    private const val NAME_MAX_LINES = 2

    private val INK = Palette.DeepBlue.toArgb()
    private val CREAM = Palette.Cream.toArgb()
    private val ACCENT = Palette.Yellow.toArgb()

    /** Tamanho do bitmap de um card, em pixels. */
    fun cardSize(density: Float): Pair<Int, Int> =
        px(WidgetGrid.CELL_WIDTH_DP, density) to px(WidgetGrid.CELL_HEIGHT_DP, density)

    fun card(context: Context, name: String, iconId: String, density: Float): Bitmap {
        val (width, height) = cardSize(density)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val gap = px(GAP_DP, density)
        val border = px(BORDER_DP, density)
        val fill = Paint().apply { isAntiAlias = false }
        fill.color = ACCENT
        canvas.drawRect(gap.toFloat(), gap.toFloat(), (width - gap).toFloat(), (height - gap).toFloat(), fill)
        fill.color = CREAM
        canvas.drawRect(
            (gap + border).toFloat(), (gap + border).toFloat(),
            (width - gap - border).toFloat(), (height - gap - border).toFloat(), fill,
        )

        val sprite = IconCatalog.optionFor(iconId).sprite
        val scale = (SPRITE_DP * density / sprite.width).toInt().coerceAtLeast(1)
        val spriteWidth = sprite.width * scale
        val spriteHeight = sprite.height * scale
        val spriteLeft = (width - spriteWidth) / 2
        val spriteTop = gap + border + px(4, density)
        canvas.drawBitmap(
            sprite.bitmap.asAndroidBitmap(),
            Rect(0, 0, sprite.width, sprite.height),
            Rect(spriteLeft, spriteTop, spriteLeft + spriteWidth, spriteTop + spriteHeight),
            Paint().apply { isFilterBitmap = false; isAntiAlias = false },
        )

        val textTop = spriteTop + spriteHeight + px(3, density)
        val layout = nameLayout(context, name, density)
        canvas.save()
        canvas.translate((width - layout.width) / 2f, textTop.toFloat())
        layout.draw(canvas)
        canvas.restore()
        return output
    }

    /**
     * O nome, em até [NAME_MAX_LINES] linhas, usando toda a largura do miolo do card: assim um nome de 8 letras,
     * como "Paulista", cabe numa linha em qualquer densidade comum em vez de quebrar a palavra no meio.
     */
    internal fun nameLayout(context: Context, name: String, density: Float): StaticLayout {
        val inner = cardSize(density).first - 2 * (px(GAP_DP, density) + px(BORDER_DP, density))
        return textLayout(context, name, INK, density, inner, NAME_MAX_LINES)
    }

    /** O aviso do widget sem favoritos, centralizado e quebrado em linhas para caber em [widthPx]. */
    fun empty(context: Context, title: String, hint: String, widthPx: Int, heightPx: Int, density: Float): Bitmap {
        val output = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val inner = widthPx - 2 * px(8, density)
        val titleLayout = textLayout(context, title, ACCENT, density, inner, maxLines = 2)
        val hintLayout = textLayout(context, hint, CREAM, density, inner, maxLines = 4)
        val gap = px(8, density)
        val total = titleLayout.height + gap + hintLayout.height
        var top = ((heightPx - total) / 2f).coerceAtLeast(0f)
        for (layout in listOf(titleLayout, hintLayout)) {
            canvas.save()
            canvas.translate((widthPx - inner) / 2f, top)
            layout.draw(canvas)
            canvas.restore()
            top += layout.height + gap
        }
        return output
    }

    /** Tamanho da letra em pixels: múltiplo de 8, que é o quadrado da fonte pixel. */
    fun textSizePx(density: Float): Int = 8 * (TEXT_DP * density / 8).roundToInt().coerceAtLeast(1)

    private fun textLayout(context: Context, text: String, color: Int, density: Float, widthPx: Int, maxLines: Int): StaticLayout {
        val paint = TextPaint().apply {
            isAntiAlias = false
            this.color = color
            typeface = ResourcesCompat.getFont(context, R.font.press_start_2p)
            textSize = textSizePx(density).toFloat()
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setLineSpacing(px(2, density).toFloat(), 1f)
            .build()
    }

    private fun px(dp: Int, density: Float): Int = (dp * density).roundToInt()
}
