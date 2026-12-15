package com.rodrigoleao.meuslocais.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelDialog
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSurface
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import java.io.File
import java.util.Locale

/** O que o diálogo mostra num estado: o texto, o botão principal e, se houver, um segundo botão. */
private class DialogContent(
    val message: String,
    val confirmLabel: String,
    val onConfirm: () -> Unit,
    val dismissLabel: String? = null,
    val extra: (@Composable () -> Unit)? = null,
)

/**
 * O diálogo de "Verificar atualizações", sem estado próprio: recebe o [state] do [UpdateViewModel] e
 * devolve o que o usuário escolheu. Um só diálogo muda de conteúdo a cada etapa, em vez de abrir um por etapa.
 *
 * @param canInstall se o Android já deixa o app abrir o instalador; senão o diálogo explica o que fazer.
 */
@Composable
fun UpdateDialog(
    state: UpdateUiState,
    currentVersion: String,
    canInstall: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    val cancel = stringResource(R.string.action_cancel)
    val close = stringResource(R.string.action_close)
    val later = stringResource(R.string.update_action_later)
    val retry = stringResource(R.string.update_action_retry)

    val content = when (state) {
        UpdateUiState.Idle -> return
        UpdateUiState.Checking -> DialogContent(stringResource(R.string.update_checking), cancel, onDismiss)
        UpdateUiState.UpToDate -> DialogContent(stringResource(R.string.update_up_to_date, currentVersion), close, onDismiss)
        UpdateUiState.CheckFailed -> DialogContent(stringResource(R.string.update_check_failed), retry, onCheck, close)
        is UpdateUiState.Available -> {
            val release = state.release
            val available = stringResource(R.string.update_available, release.version.toString(), currentVersion)
            val message = if (release.sizeBytes > 0) {
                available + "\n\n" + stringResource(R.string.update_available_size, megabytes(release.sizeBytes))
            } else {
                available
            }
            DialogContent(message, stringResource(R.string.update_action_download), onDownload, later)
        }
        is UpdateUiState.Downloading -> DialogContent(
            message = stringResource(R.string.update_downloading, state.release.version.toString()),
            confirmLabel = cancel,
            onConfirm = onDismiss,
            extra = { DownloadProgress(state.downloaded, state.total) },
        )
        is UpdateUiState.ReadyToInstall -> {
            val ready = stringResource(R.string.update_ready, state.release.version.toString())
            val message = if (canInstall) ready else ready + "\n\n" + stringResource(R.string.update_needs_permission)
            DialogContent(message, stringResource(R.string.update_action_install), { onInstall(state.apk) }, later)
        }
        is UpdateUiState.DownloadFailed -> DialogContent(
            stringResource(R.string.update_download_failed, state.release.version.toString()),
            retry,
            onDownload,
            close,
        )
    }

    PixelDialog(
        title = stringResource(R.string.update_title),
        message = content.message,
        confirmLabel = content.confirmLabel,
        onConfirm = content.onConfirm,
        onDismiss = onDismiss,
        dismissLabel = content.dismissLabel,
        extraContent = content.extra,
    )
}

/** Barra de andamento no estilo do app; sem o tamanho total, fica vazia e sem porcentagem. */
@Composable
private fun DownloadProgress(downloaded: Long, total: Long) {
    val colors = PixelTheme.colors
    val percent = if (total > 0) (downloaded * 100 / total).toInt().coerceIn(0, 100) else null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PixelSurface(
            modifier = Modifier.fillMaxWidth().height(24.dp),
            fill = colors.slot,
            border = colors.slotBorder,
            borderWidth = 2.dp,
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((percent ?: 0) / 100f)
                    .background(colors.primary),
            )
        }
        if (percent != null) {
            PixelText(
                stringResource(R.string.update_progress, percent),
                style = PixelTheme.type.small,
                color = colors.textSecondary,
            )
        }
    }
}

/** "1,5": megabytes com uma casa, com a vírgula do pt-BR. */
private fun megabytes(bytes: Long): String = String.format(Locale.forLanguageTag("pt-BR"), "%.1f", bytes / 1_048_576.0)
