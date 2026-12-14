package com.rodrigoleao.meuslocais.core.shortcuts

import android.content.Context
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.PlanShortcutsUseCase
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
 * Mantém os atalhos do launcher iguais aos locais: observa o banco enquanto o processo vive e republica
 * quando algo muda (um favorito novo, a grade reordenada, um nome editado, um local excluído). Assim
 * nenhuma tela precisa lembrar de atualizar atalhos.
 */
@Singleton
class LauncherShortcutsSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getLocations: GetLocationsUseCase,
    private val planShortcuts: PlanShortcutsUseCase,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Começa a observar; chamar uma vez, na criação do app. */
    @OptIn(FlowPreview::class)
    fun start(): Job = scope.launch {
        getLocations()
            // Arrastar um card na grade grava várias vezes seguidas; só o estado final interessa.
            .debounce(DEBOUNCE_MS)
            .map { locations -> planShortcuts(locations, LauncherShortcuts.pinnedLocationIds(context), LauncherShortcuts.dynamicLimit(context)) }
            .distinctUntilChanged()
            .collect { plan -> LauncherShortcuts.publish(context, plan) }
    }

    private companion object {
        const val DEBOUNCE_MS = 300L
    }
}
