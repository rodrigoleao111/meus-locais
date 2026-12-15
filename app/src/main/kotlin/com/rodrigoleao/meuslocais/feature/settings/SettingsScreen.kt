package com.rodrigoleao.meuslocais.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rodrigoleao.meuslocais.BuildConfig
import com.rodrigoleao.meuslocais.R
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelButton
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelButtonStyle
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelDialog
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelPanel
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelSprite
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelText
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelToastHost
import com.rodrigoleao.meuslocais.core.designsystem.components.PixelTopBar
import com.rodrigoleao.meuslocais.core.designsystem.components.ToastKind
import com.rodrigoleao.meuslocais.core.designsystem.components.rememberPixelToastState
import com.rodrigoleao.meuslocais.core.designsystem.sprites.GlyphArt
import com.rodrigoleao.meuslocais.core.designsystem.sprites.Sprite
import com.rodrigoleao.meuslocais.core.designsystem.theme.PixelTheme
import com.rodrigoleao.meuslocais.core.util.ApkInstaller
import com.rodrigoleao.meuslocais.core.util.ExternalLaunchers
import com.rodrigoleao.meuslocais.domain.model.GridColumns
import com.rodrigoleao.meuslocais.domain.model.ThemeMode

@Composable
fun SettingsScreen(
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: UpdateViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val gridColumns by viewModel.gridColumns.collectAsStateWithLifecycle()
    val update by updateViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberPixelToastState()
    val rateFailed = stringResource(R.string.rate_failed)
    val installFailed = stringResource(R.string.update_install_failed)

    // O usuário libera "Instalar apps desconhecidos" numa tela do Android e volta: relê ao voltar.
    var canInstall by remember { mutableStateOf(ApkInstaller.canInstall(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canInstall = ApkInstaller.canInstall(context) }

    Box(modifier.fillMaxSize()) {
        SettingsContent(
            themeMode = themeMode,
            versionName = BuildConfig.VERSION_NAME,
            onThemeSelected = viewModel::onThemeSelected,
            gridColumns = gridColumns,
            onGridColumnsSelected = viewModel::onGridColumnsSelected,
            onManage = onManage,
            onRate = {
                if (!ExternalLaunchers.openStoreListing(context)) toast.show(rateFailed, ToastKind.Error)
            },
            onCheckUpdate = updateViewModel::check,
        )
        UpdateDialog(
            state = update,
            currentVersion = BuildConfig.VERSION_NAME,
            canInstall = canInstall,
            onCheck = updateViewModel::check,
            onDownload = updateViewModel::download,
            onInstall = { apk ->
                // Sem a liberação do Android o instalador nem abre: leva o usuário à tela onde ela se dá.
                val opened = if (ApkInstaller.canInstall(context)) {
                    ApkInstaller.install(context, apk)
                } else {
                    ApkInstaller.openInstallPermissionSettings(context)
                }
                if (!opened) {
                    updateViewModel.dismiss()
                    toast.show(installFailed, ToastKind.Error)
                }
            },
            onDismiss = updateViewModel::dismiss,
        )
        PixelToastHost(toast, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
fun SettingsContent(
    themeMode: ThemeMode,
    versionName: String,
    onThemeSelected: (ThemeMode) -> Unit,
    gridColumns: GridColumns,
    onGridColumnsSelected: (GridColumns) -> Unit,
    onManage: () -> Unit,
    onRate: () -> Unit,
    onCheckUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PixelTheme.colors
    var showAbout by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        PixelTopBar(title = stringResource(R.string.settings_title))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsRow(GlyphArt.CLIPBOARD, stringResource(R.string.settings_manage), onManage)

            PixelPanel(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PixelText(
                        stringResource(R.string.settings_theme).uppercase(),
                        style = PixelTheme.type.heading,
                        color = colors.title,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ThemeChoice(R.string.settings_theme_night, ThemeMode.NIGHT, themeMode, onThemeSelected, Modifier.weight(1f))
                        ThemeChoice(R.string.settings_theme_day, ThemeMode.DAY, themeMode, onThemeSelected, Modifier.weight(1f))
                    }
                }
            }

            PixelPanel(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PixelText(
                        stringResource(R.string.settings_columns).uppercase(),
                        style = PixelTheme.type.heading,
                        color = colors.title,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GridColumns.entries.forEach { option ->
                            ColumnsChoice(option, gridColumns, onGridColumnsSelected, Modifier.weight(1f))
                        }
                    }
                    PixelText(
                        stringResource(R.string.settings_columns_hint),
                        style = PixelTheme.type.small,
                        color = colors.textSecondary,
                    )
                }
            }

            SettingsRow(GlyphArt.INFO, stringResource(R.string.settings_about)) { showAbout = true }
            SettingsRow(GlyphArt.CHECK, stringResource(R.string.settings_privacy)) { showPrivacy = true }
            SettingsRow(GlyphArt.STAR, stringResource(R.string.settings_rate), onRate)
            SettingsRow(GlyphArt.DOWNLOAD, stringResource(R.string.settings_update), onCheckUpdate)

            PixelText(
                stringResource(R.string.settings_version, versionName),
                style = PixelTheme.type.small,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }

    if (showAbout) {
        PixelDialog(
            title = stringResource(R.string.settings_about),
            message = stringResource(R.string.about_body),
            confirmLabel = stringResource(R.string.action_close),
            onConfirm = { showAbout = false },
            onDismiss = { showAbout = false },
        )
    }
    if (showPrivacy) {
        PixelDialog(
            title = stringResource(R.string.settings_privacy),
            message = stringResource(R.string.privacy_body),
            confirmLabel = stringResource(R.string.action_close),
            onConfirm = { showPrivacy = false },
            onDismiss = { showPrivacy = false },
        )
    }
}

@Composable
private fun ThemeChoice(
    label: Int,
    mode: ThemeMode,
    current: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = mode == current
    PixelButton(
        label = stringResource(label),
        onClick = { onSelect(mode) },
        modifier = modifier.semantics { this.selected = selected },
        style = if (selected) PixelButtonStyle.Primary else PixelButtonStyle.Neutral,
        glyph = if (selected) GlyphArt.CHECK else null,
    )
}

/** O rótulo é só o número; a descrição de acessibilidade diz "N colunas". */
@Composable
private fun ColumnsChoice(
    option: GridColumns,
    current: GridColumns,
    onSelect: (GridColumns) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = option == current
    val description = stringResource(R.string.settings_columns_option, option.count)
    PixelButton(
        label = option.count.toString(),
        onClick = { onSelect(option) },
        modifier = modifier.semantics {
            this.selected = selected
            contentDescription = description
        },
        style = if (selected) PixelButtonStyle.Primary else PixelButtonStyle.Neutral,
        glyph = if (selected) GlyphArt.CHECK else null,
    )
}

@Composable
private fun SettingsRow(glyph: Sprite, label: String, onClick: () -> Unit) {
    val colors = PixelTheme.colors
    PixelPanel(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            PixelSprite(glyph, width = 22.dp, tint = colors.accent)
            PixelText(label, style = PixelTheme.type.bodyStrong, modifier = Modifier.weight(1f))
            PixelSprite(GlyphArt.CHEVRON, width = 18.dp, tint = colors.textSecondary)
        }
    }
}
