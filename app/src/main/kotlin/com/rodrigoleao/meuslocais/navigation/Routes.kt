package com.rodrigoleao.meuslocais.navigation

import android.net.Uri

/** Rotas do app e as chaves dos argumentos e resultados trocados entre telas. */
object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val MANAGE = "manage"
    const val ADD = "add?$ARG_SHARED={$ARG_SHARED}"
    const val EDIT = "edit/{$ARG_ID}"
    const val DETAILS = "details/{$ARG_ID}"
    const val ICONS = "icons/{$ARG_ICON}"

    /** Cadastro; com [shared], o formulário já abre com o texto que o Maps compartilhou. */
    fun add(shared: String? = null) = if (shared == null) "add" else "add?$ARG_SHARED=${Uri.encode(shared)}"
    fun edit(id: Long) = "edit/$id"
    fun details(id: Long) = "details/$id"
    fun icons(selectedIconId: String) = "icons/$selectedIconId"

    /** Telas com a barra de navegação inferior. */
    val withBottomBar = setOf(HOME, FAVORITES, SETTINGS)
}

const val ARG_ID = "id"
const val ARG_ICON = "icon"

/** Texto compartilhado pelo Maps, entregue ao formulário de cadastro. */
const val ARG_SHARED = "shared"

/** Resultado "ícone escolhido", gravado pela tela de ícones no `savedStateHandle` do formulário. */
const val RESULT_ICON = "iconId"

/** Resultado "novo local salvo", lido pela Home para mostrar "Novo destino desbloqueado!". */
const val RESULT_UNLOCKED = "unlocked"

/** Resultado "local editado", lido pelos Detalhes. */
const val RESULT_UPDATED = "updated"
