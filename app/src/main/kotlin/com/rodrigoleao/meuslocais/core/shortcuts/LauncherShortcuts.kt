package com.rodrigoleao.meuslocais.core.shortcuts

import android.content.Context
import android.util.Log
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.domain.usecase.PlanShortcutsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ShortcutPlan
import com.rodrigoleao.meuslocais.feature.shortcut.RouteShortcutActivity

/**
 * Atalhos do launcher: o toque longo no ícone do app (dinâmicos) e o local fixado na tela inicial.
 *
 * Os dois abrem a [RouteShortcutActivity], que lê o local do banco na hora de abrir: o atalho guarda só o
 * id, então editar o link ou o modo de transporte vale para quem já fixou o local. Só nome e ícone ficam
 * gravados no atalho, e [publish] os mantém em dia.
 */
object LauncherShortcuts {

    private const val ID_PREFIX = "local-"
    private const val TAG = "LauncherShortcuts"

    /** Id do atalho de um local. É por ele que o sistema liga o atalho fixado ao local. */
    fun shortcutId(locationId: Long): String = "$ID_PREFIX$locationId"

    /** O inverso de [shortcutId]; `null` se o id não é de um atalho nosso. */
    fun locationIdOf(shortcutId: String): Long? =
        if (shortcutId.startsWith(ID_PREFIX)) shortcutId.removePrefix(ID_PREFIX).toLongOrNull() else null

    /** Quantos atalhos dinâmicos publicar: o nosso teto, ou o do sistema se for menor. */
    fun dynamicLimit(context: Context): Int =
        minOf(PlanShortcutsUseCase.MAX_DYNAMIC, ShortcutManagerCompat.getMaxShortcutCountPerActivity(context))

    /** Ids dos locais que têm atalho fixado na tela inicial agora. */
    fun pinnedLocationIds(context: Context): Set<Long> =
        ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED)
            .mapNotNull { locationIdOf(it.id) }
            .toSet()

    /** Os atalhos que o [plan] pede, prontos para entregar ao sistema. */
    internal class Infos(val dynamic: List<ShortcutInfoCompat>, val pinned: List<ShortcutInfoCompat>)

    internal fun infosFor(context: Context, plan: ShortcutPlan): Infos {
        val ranks = plan.dynamic.withIndex().associate { (rank, location) -> location.id to rank }
        return Infos(
            dynamic = plan.dynamic.mapIndexed { rank, location -> info(context, location.id, location.name, location.iconId, rank) },
            // Um favorito fixado é o mesmo atalho nas duas listas: atualizar com outro rank desarrumaria o toque longo.
            pinned = plan.pinnedToRefresh.map { info(context, it.id, it.name, it.iconId, ranks[it.id] ?: 0) },
        )
    }

    /** Aplica o [plan]: troca os dinâmicos, atualiza nome e ícone dos fixados e desativa os de locais excluídos. */
    fun publish(context: Context, plan: ShortcutPlan) {
        try {
            val infos = infosFor(context, plan)
            ShortcutManagerCompat.setDynamicShortcuts(context, infos.dynamic)
            if (infos.pinned.isNotEmpty()) ShortcutManagerCompat.updateShortcuts(context, infos.pinned)
            if (plan.pinnedToDisable.isNotEmpty()) {
                ShortcutManagerCompat.disableShortcuts(
                    context,
                    plan.pinnedToDisable.map(::shortcutId),
                    context.getString(R.string.shortcut_disabled_message),
                )
            }
        } catch (error: RuntimeException) {
            // Atalho é um extra: se o launcher recusar (limite de chamadas, por exemplo), o app segue normal.
            Log.w(TAG, "Não foi possível atualizar os atalhos", error)
        }
    }

    /** `true` se o launcher deixa o app pedir um atalho na tela inicial. */
    fun canPin(context: Context): Boolean = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    /** O local já tem atalho na tela inicial? Nesse caso o sistema nem pergunta de novo. */
    fun isPinned(context: Context, locationId: Long): Boolean = locationId in pinnedLocationIds(context)

    /**
     * Pede ao launcher para fixar o local na tela inicial. Quem confirma é o usuário, numa janela do
     * próprio launcher: `true` quer dizer só que o pedido foi feito.
     */
    fun requestPin(context: Context, id: Long, name: String, iconId: String): Boolean =
        try {
            ShortcutManagerCompat.requestPinShortcut(context, info(context, id, name, iconId), null)
        } catch (error: RuntimeException) {
            Log.w(TAG, "Não foi possível pedir o atalho fixado", error)
            false
        }

    internal fun info(context: Context, id: Long, name: String, iconId: String, rank: Int = 0): ShortcutInfoCompat =
        ShortcutInfoCompat.Builder(context, shortcutId(id))
            .setShortLabel(name)
            .setLongLabel(name)
            .setIcon(ShortcutIcons.of(context, iconId))
            .setIntent(RouteShortcutActivity.intent(context, id))
            .setRank(rank)
            .build()
}
