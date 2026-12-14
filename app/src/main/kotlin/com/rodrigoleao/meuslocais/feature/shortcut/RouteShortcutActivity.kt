package com.rodrigoleao.meuslocais.feature.shortcut

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.util.ExternalLaunchers
import com.rodrigoleao.meuslocais.domain.usecase.BuildDirectionsUrlUseCase
import com.rodrigoleao.meuslocais.domain.usecase.GetLocationByIdUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Destino dos atalhos do launcher: abre a rota do local direto no Google Maps e some, sem mostrar tela.
 * O local é lido do banco a cada toque, então o atalho nunca fica com um link ou um modo de transporte velho.
 * Se não dá para abrir (local excluído, link sem destino, nada que abra o link), avisa com um toast.
 */
@AndroidEntryPoint
class RouteShortcutActivity : ComponentActivity() {

    @Inject lateinit var getLocationById: GetLocationByIdUseCase

    @Inject lateinit var buildDirectionsUrl: BuildDirectionsUrlUseCase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Recriada (rotação, processo morto) sem ter sido tocada de novo: não abre a rota outra vez.
        if (savedInstanceState != null) return finish()

        val id = intent.getLongExtra(EXTRA_LOCATION_ID, NO_ID)
        lifecycleScope.launch {
            val location = getLocationById(id).first()
            val url = location?.let(buildDirectionsUrl::invoke)
            val problem = when {
                location == null -> R.string.details_not_found
                url == null -> R.string.maps_invalid_destination
                !ExternalLaunchers.openRoute(this@RouteShortcutActivity, url) -> R.string.maps_open_failed
                else -> null
            }
            if (problem != null) Toast.makeText(this@RouteShortcutActivity, problem, Toast.LENGTH_LONG).show()
            finish()
        }
    }

    companion object {
        private const val ACTION_OPEN_ROUTE = "com.rodrigoleao.meuslocais.action.OPEN_ROUTE"
        internal const val EXTRA_LOCATION_ID = "com.rodrigoleao.meuslocais.extra.LOCATION_ID"
        private const val NO_ID = -1L

        /** O `Intent` que os atalhos disparam. O sistema exige uma ação, por isso ela existe. */
        fun intent(context: Context, locationId: Long): Intent =
            Intent(context, RouteShortcutActivity::class.java)
                .setAction(ACTION_OPEN_ROUTE)
                .putExtra(EXTRA_LOCATION_ID, locationId)
    }
}
