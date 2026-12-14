package com.rodrigoleao.meuslocais.core.widget

import android.content.Context
import com.rodrigoleao.meuslocais.domain.usecase.GetFavoriteLocationsUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Mantém o widget igual aos favoritos: observa o banco enquanto o processo vive e redesenha quando um
 * favorito entra, sai, muda de nome ou de ícone, ou a grade é reordenada. Mudar só o link ou o modo de
 * transporte não redesenha nada: o card não mostra isso, e o toque lê o local do banco.
 */
@Singleton
class FavoritesWidgetSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getFavorites: GetFavoriteLocationsUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Começa a observar; chamar uma vez, na criação do app. */
    @OptIn(FlowPreview::class)
    fun start(): Job = scope.launch {
        getFavorites()
            .map(FavoritesWidget::items)
            .distinctUntilChanged()
            // Arrastar um card na grade grava várias vezes seguidas; só o estado final interessa.
            .debounce(DEBOUNCE_MS)
            .collect { items -> FavoritesWidget.updateAll(context, items) }
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
    }
}
