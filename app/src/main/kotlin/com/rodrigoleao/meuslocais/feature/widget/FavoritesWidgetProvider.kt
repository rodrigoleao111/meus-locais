package com.rodrigoleao.meuslocais.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.rodrigoleao.meuslocais.core.widget.FavoritesWidget
import com.rodrigoleao.meuslocais.domain.usecase.GetFavoriteLocationsUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Ponto de entrada do widget dos favoritos. O sistema o chama quando o widget é colocado na tela, quando
 * o aparelho reinicia e quando o usuário muda o tamanho dele; o resto do tempo, quem mantém o desenho em dia
 * é o [com.rodrigoleao.meuslocais.core.widget.FavoritesWidgetSync].
 */
@AndroidEntryPoint
class FavoritesWidgetProvider : AppWidgetProvider() {

    @Inject lateinit var getFavorites: GetFavoriteLocationsUseCase

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        refresh(context, manager, widgetIds)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, widgetId: Int, newOptions: Bundle) {
        refresh(context, manager, intArrayOf(widgetId))
    }

    /** Lê o banco fora da thread do receptor, mantendo o receptor vivo até terminar (`goAsync`). */
    private fun refresh(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val items = FavoritesWidget.items(getFavorites().first())
                widgetIds.forEach { FavoritesWidget.update(context, manager, it, items) }
            } finally {
                pending.finish()
            }
        }
    }
}
