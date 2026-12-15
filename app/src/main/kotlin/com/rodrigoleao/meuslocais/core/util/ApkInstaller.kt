package com.rodrigoleao.meuslocais.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Entrega um APK baixado ao instalador do Android. O app não instala nada sozinho: o sistema mostra a
 * confirmação, e só mostra se o usuário tiver liberado "Instalar apps desconhecidos" para o Meus Locais.
 */
object ApkInstaller {

    private const val APK_MIME = "application/vnd.android.package-archive"

    /** O Android só deixa o app abrir o instalador depois que o usuário libera a opção nos ajustes. */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Abre a tela do Android em que o usuário libera a instalação de apps por este app. */
    fun openInstallPermissionSettings(context: Context): Boolean = ExternalLaunchers.start(
        context,
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
    )

    /** @return `false` se o arquivo não pode ser entregue ou se nada no aparelho abre o instalador. */
    fun install(context: Context, apk: File): Boolean {
        val uri = try {
            uriFor(context, apk)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return ExternalLaunchers.start(context, intent)
    }

    /** O endereço `content://` do APK, que só vale para a pasta `updates` do cache (ver `update_file_paths.xml`). */
    internal fun uriFor(context: Context, apk: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
}
