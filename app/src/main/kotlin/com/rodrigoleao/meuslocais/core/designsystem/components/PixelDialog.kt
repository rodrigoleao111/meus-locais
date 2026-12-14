package com.rodrigoleao.meuslocais.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme

/**
 * Caixa de diálogo no estilo RPG. Com [dismissLabel] vira uma confirmação (dois botões); sem ele,
 * é só um aviso com um botão.
 */
@Composable
fun PixelDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String? = null,
    danger: Boolean = false,
    extraContent: (@Composable () -> Unit)? = null,
) {
    val colors = PixelTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PixelPanel(
            modifier = modifier.padding(horizontal = 24.dp).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PixelText(title.uppercase(), style = PixelTheme.type.heading, color = colors.title)
                PixelText(message, style = PixelTheme.type.body)
                extraContent?.invoke()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (dismissLabel != null) {
                        PixelButton(
                            label = dismissLabel,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            style = PixelButtonStyle.Neutral,
                        )
                    }
                    PixelButton(
                        label = confirmLabel,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        style = if (danger) PixelButtonStyle.Danger else PixelButtonStyle.Primary,
                    )
                }
            }
        }
    }
}
