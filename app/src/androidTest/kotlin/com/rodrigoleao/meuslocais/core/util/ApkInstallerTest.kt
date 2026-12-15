package com.rodrigoleao.meuslocais.core.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/**
 * O que dá para conferir sem abrir o instalador do Android: que o app pode pedi-lo e que o
 * FileProvider entrega só a pasta do download. O instalador em si foi conferido no emulador.
 */
@RunWith(AndroidJUnit4::class)
class ApkInstallerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun oAppDeclaraAPermissaoDeAbrirOInstalador() {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)

        assertThat(info.requestedPermissions.orEmpty().toList()).contains(Manifest.permission.REQUEST_INSTALL_PACKAGES)
    }

    @Test
    fun oEnderecoDoApkBaixadoEUmContentUriDoProprioApp() {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apk = File(dir, "meus-locais-9.9.9.apk").apply { writeBytes(byteArrayOf(42)) }
        try {
            val uri = ApkInstaller.uriFor(context, apk)

            assertThat(uri.scheme).isEqualTo("content")
            assertThat(uri.authority).isEqualTo("${context.packageName}.fileprovider")
            context.contentResolver.openInputStream(uri)!!.use { assertThat(it.read()).isEqualTo(42) }
        } finally {
            apk.delete()
        }
    }

    @Test
    fun arquivoForaDaPastaDeAtualizacoesNaoEEntregue() {
        val outside = File(context.filesDir, "meus-locais-9.9.9.apk").apply { writeBytes(byteArrayOf(1)) }
        try {
            assertThat(ApkInstaller.install(context, outside)).isFalse()
        } finally {
            outside.delete()
        }
    }

    @Test
    fun saberSeDaParaInstalarNaoQuebra() {
        // O valor depende de o usuário ter liberado "Instalar apps desconhecidos"; aqui basta responder.
        assertThat(ApkInstaller.canInstall(context)).isAnyOf(true, false)
    }
}
