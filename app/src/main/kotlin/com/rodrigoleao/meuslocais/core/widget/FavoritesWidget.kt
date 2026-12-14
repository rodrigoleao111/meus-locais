package com.rodrigoleao.meuslocais.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.os.BundleCompat
import com.rodrigoleao.meuslocais.MainActivity
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.feature.shortcut.RouteShortcutActivity
import com.rodrigoleao.meuslocais.feature.widget.FavoritesWidgetProvider

/** O que o widget mostra de um favorito: o suficiente para desenhar o card e abrir a rota. */
data class WidgetItem(val id: Long, val name: String, val iconId: String)

/** Um tamanho possível do widget, em dp. */
internal data class WidgetSize(val widthDp: Int, val heightDp: Int)

/**
 * O widget dos favoritos: os favoritos em cards, na ordem da grade, e um toque abre a rota do local direto
 * no Maps, pela mesma [RouteShortcutActivity] dos atalhos (que lê o local do banco na hora, então editar o
 * link ou o modo de transporte vale para o widget também).
 */
object FavoritesWidget {

    private const val TAG = "FavoritesWidget"

    /** Tamanho assumido quando o launcher ainda não informou o do widget (o padrão de 4x2 células). */
    private const val DEFAULT_WIDTH_DP = 250
    private const val DEFAULT_HEIGHT_DP = 110

    private val ROWS = intArrayOf(R.id.row_0, R.id.row_1, R.id.row_2)
    private val CELLS = arrayOf(
        intArrayOf(R.id.cell_0_0, R.id.cell_0_1, R.id.cell_0_2, R.id.cell_0_3),
        intArrayOf(R.id.cell_1_0, R.id.cell_1_1, R.id.cell_1_2, R.id.cell_1_3),
        intArrayOf(R.id.cell_2_0, R.id.cell_2_1, R.id.cell_2_2, R.id.cell_2_3),
    )

    fun items(favorites: List<Location>): List<WidgetItem> = favorites.map { WidgetItem(it.id, it.name, it.iconId) }

    /** Redesenha todos os widgets que o usuário colocou na tela inicial; não faz nada se não há nenhum. */
    fun updateAll(context: Context, items: List<WidgetItem>) {
        val manager = AppWidgetManager.getInstance(context)
        manager.getAppWidgetIds(ComponentName(context, FavoritesWidgetProvider::class.java))
            .forEach { update(context, manager, it, items) }
    }

    fun update(context: Context, manager: AppWidgetManager, widgetId: Int, items: List<WidgetItem>) {
        val sizes = sizesOf(context, manager.getAppWidgetOptions(widgetId))
        try {
            manager.updateAppWidget(widgetId, responsiveViews(context, sizes, items))
        } catch (error: RuntimeException) {
            // Um widget é um extra: se o launcher recusar (imagens grandes demais, por exemplo), o app segue normal.
            Log.w(TAG, "Não foi possível atualizar o widget", error)
        }
    }

    /**
     * Os tamanhos que o widget pode ter, um por orientação do aparelho. No Android 12 o launcher os informa
     * numa lista; antes disso só há a largura e a altura mínimas e máximas, e vale o par da orientação atual
     * (retrato: largura mínima e altura máxima; paisagem: o contrário).
     */
    internal fun sizesOf(context: Context, options: Bundle): List<WidgetSize> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val listed = BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
                .orEmpty()
                .map { WidgetSize(it.width.toInt(), it.height.toInt()) }
                .filter { it.widthDp > 0 && it.heightDp > 0 }
            if (listed.isNotEmpty()) return listed
        }
        fun dp(key: String, fallback: Int) = options.getInt(key, 0).takeIf { it > 0 } ?: fallback
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val size = if (landscape) {
            WidgetSize(dp(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, DEFAULT_WIDTH_DP), dp(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, DEFAULT_HEIGHT_DP))
        } else {
            WidgetSize(dp(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, DEFAULT_WIDTH_DP), dp(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, DEFAULT_HEIGHT_DP))
        }
        return listOf(size)
    }

    /**
     * O widget para todos os tamanhos que ele pode ter. Quando a grade muda de um tamanho para outro (um tablet
     * que gira, por exemplo) o launcher escolhe sozinho o desenho certo, sem esperar o app; quando é a mesma,
     * um desenho só basta e poupa memória (cada card é uma imagem).
     */
    internal fun responsiveViews(context: Context, sizes: List<WidgetSize>, items: List<WidgetItem>): RemoteViews {
        val distinct = sizes.distinctBy { WidgetGrid.forSize(it.widthDp, it.heightDp) }
        if (distinct.size == 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return views(context, distinct.first().widthDp, distinct.first().heightDp, items)
        }
        return RemoteViews(distinct.associate { SizeF(it.widthDp.toFloat(), it.heightDp.toFloat()) to views(context, it.widthDp, it.heightDp, items) })
    }

    /** Monta o widget para um tamanho em dp: os cards que cabem, cada um com a sua rota, ou o aviso de vazio. */
    internal fun views(context: Context, widthDp: Int, heightDp: Int, items: List<WidgetItem>): RemoteViews {
        val density = context.resources.displayMetrics.density
        val grid = WidgetGrid.forSize(widthDp, heightDp)
        val shown = items.take(grid.capacity)
        val views = RemoteViews(context.packageName, R.layout.widget_favorites)

        for (row in ROWS.indices) {
            val firstInRow = row * grid.columns
            views.setViewVisibility(ROWS[row], if (row < grid.rows && firstInRow < shown.size) View.VISIBLE else View.GONE)
            for (column in CELLS[row].indices) {
                val index = firstInRow + column
                val cell = CELLS[row][column]
                if (row < grid.rows && column < grid.columns && index < shown.size) {
                    val item = shown[index]
                    views.setImageViewBitmap(cell, WidgetCards.card(context, item.name, item.iconId, density))
                    views.setContentDescription(cell, context.getString(R.string.widget_open_route, item.name))
                    views.setOnClickPendingIntent(cell, routeIntent(context, item.id))
                    views.setViewVisibility(cell, View.VISIBLE)
                } else {
                    views.setViewVisibility(cell, View.GONE)
                }
            }
        }

        if (shown.isEmpty()) {
            val width = ((widthDp - 2 * WidgetGrid.PADDING_DP) * density).toInt()
            val height = ((heightDp - 2 * WidgetGrid.PADDING_DP) * density).toInt()
            views.setImageViewBitmap(
                R.id.widget_empty,
                WidgetCards.empty(
                    context,
                    title = context.getString(R.string.favorites_empty_title),
                    hint = context.getString(R.string.favorites_empty_message),
                    widthPx = width,
                    heightPx = height,
                    density = density,
                ),
            )
            views.setOnClickPendingIntent(R.id.widget_empty, openAppIntent(context))
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_empty, View.GONE)
        }
        return views
    }

    /**
     * O código de requisição é o id do local: o `PendingIntent` ignora os extras ao comparar, então sem isso
     * todos os cards disparariam a rota do último a ser criado.
     */
    private fun routeIntent(context: Context, locationId: Long): PendingIntent =
        PendingIntent.getActivity(
            context,
            locationId.toInt(),
            RouteShortcutActivity.intent(context, locationId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            OPEN_APP_REQUEST,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Os ids dos locais são positivos, então um código negativo nunca colide com o de um card. */
    private const val OPEN_APP_REQUEST = -1
}
