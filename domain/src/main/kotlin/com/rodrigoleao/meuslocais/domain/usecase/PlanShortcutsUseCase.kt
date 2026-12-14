package com.rodrigoleao.meuslocais.domain.usecase

import com.rodrigoleao.meuslocais.domain.model.Location

/**
 * O que o app deve publicar como atalho do launcher, dado o estado atual dos locais.
 *
 * @property dynamic atalhos do toque longo no ícone do app, na ordem em que devem aparecer.
 * @property pinnedToRefresh locais que têm atalho fixado na tela inicial e ainda existem: o rótulo e o ícone
 * do atalho precisam acompanhar o nome e o ícone atuais.
 * @property pinnedToDisable ids de locais que têm atalho fixado mas foram excluídos: o atalho deve ser desativado.
 */
data class ShortcutPlan(
    val dynamic: List<Location>,
    val pinnedToRefresh: List<Location>,
    val pinnedToDisable: List<Long>,
)

/**
 * Decide os atalhos do launcher. O critério dos dinâmicos são os **favoritos, na ordem da grade**: quem
 * favorita um local já diz que ele importa, e a ordem da grade é a que o usuário montou. O Android limita
 * a poucos atalhos dinâmicos (e os launchers mostram uns 4), então os que passam do limite ficam de fora.
 *
 * Os atalhos fixados na tela inicial são escolha explícita do usuário e não têm limite nem dependem de
 * favorito; aqui só se decide o que atualizar e o que desativar.
 */
class PlanShortcutsUseCase {

    /**
     * @param locations todos os locais salvos.
     * @param pinnedIds ids dos locais que têm atalho fixado agora.
     * @param limit quantos atalhos dinâmicos publicar, no máximo (o app passa o menor entre [MAX_DYNAMIC] e o do sistema).
     */
    operator fun invoke(locations: List<Location>, pinnedIds: Set<Long>, limit: Int = MAX_DYNAMIC): ShortcutPlan {
        val byId = locations.associateBy { it.id }
        return ShortcutPlan(
            dynamic = locations
                .filter { it.isFavorite }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                .take(limit.coerceAtLeast(0)),
            pinnedToRefresh = pinnedIds.sorted().mapNotNull { byId[it] },
            pinnedToDisable = pinnedIds.filter { it !in byId }.sorted(),
        )
    }

    companion object {
        /** Quantos atalhos o toque longo mostra: o que os launchers costumam exibir. */
        const val MAX_DYNAMIC = 4
    }
}
