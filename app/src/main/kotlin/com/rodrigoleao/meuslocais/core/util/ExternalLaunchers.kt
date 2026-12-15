package com.rodrigoleao.meuslocais.core.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Abre links fora do app, sem pedir nenhuma permissão. `startActivity` não depende de visibilidade
 * de pacotes: se ninguém atende a intent, lança [ActivityNotFoundException] e tentamos a próxima opção.
 */
object ExternalLaunchers {

    private const val MAPS_PACKAGE = "com.google.android.apps.maps"

    /**
     * Abre a rota [directionsUrl] no app do Google Maps. Sem o Maps (ou com ele desativado), qualquer
     * app que abra o link serve, normalmente o navegador, que mostra a mesma rota na web.
     *
     * @return `false` se nada no aparelho conseguiu abrir o link.
     */
    fun openRoute(context: Context, directionsUrl: String): Boolean {
        val uri = Uri.parse(directionsUrl)
        return start(context, Intent(Intent.ACTION_VIEW, uri).setPackage(MAPS_PACKAGE)) ||
            start(context, Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
    }

    /** Abre a página do app na Play Store (app da loja primeiro, depois o navegador). */
    fun openStoreListing(context: Context): Boolean {
        val id = context.packageName
        return start(context, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id"))) ||
            start(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id"))
                    .addCategory(Intent.CATEGORY_BROWSABLE),
            )
    }

    internal fun start(context: Context, intent: Intent): Boolean = try {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
