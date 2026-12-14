package com.rodrigoleao.meuslocais.feature.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelToastState
import com.rodrigoleao.meuslocais.core.designsystem.components.ToastKind
import com.rodrigoleao.meuslocais.core.util.ExternalLaunchers

/**
 * Devolve a ação "abrir a rota": recebe a URL pronta do local (ou `null` se ele não tem destino
 * válido) e, quando não dá para abrir, avisa o usuário em vez de falhar em silêncio.
 */
@Composable
fun rememberRouteOpener(toast: PixelToastState): (String?) -> Unit {
    val context = LocalContext.current
    val invalidText = stringResource(R.string.maps_invalid_destination)
    val openFailedText = stringResource(R.string.maps_open_failed)
    return remember(context, toast, invalidText, openFailedText) {
        { url ->
            when {
                url == null -> toast.show(invalidText, ToastKind.Error)
                !ExternalLaunchers.openRoute(context, url) -> toast.show(openFailedText, ToastKind.Error)
            }
        }
    }
}
