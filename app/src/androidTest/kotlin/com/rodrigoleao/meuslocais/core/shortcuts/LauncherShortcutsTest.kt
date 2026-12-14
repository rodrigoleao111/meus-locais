package com.rodrigoleao.meuslocais.core.shortcuts

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.core.designsystem.sprites.IconCatalog
import com.rodrigoleao.meuslocais.core.designsystem.sprites.SPRITE_PALETTE
import com.rodrigoleao.meuslocais.domain.model.Location
import com.rodrigoleao.meuslocais.domain.usecase.PlanShortcutsUseCase
import com.rodrigoleao.meuslocais.domain.usecase.ShortcutPlan
import com.rodrigoleao.meuslocais.feature.shortcut.RouteShortcutActivity
import org.junit.Test
import org.junit.runner.RunWith

/**
 * O que dá para conferir sem mexer nos atalhos de verdade: o app já publica os seus assim que sobe, então
 * escrever no mesmo gerenciador daqui competiria com ele.
 */
@RunWith(AndroidJUnit4::class)
class LauncherShortcutsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun atalhoCarregaIdNomeOrdemEARotaDoLocal() {
        val info = LauncherShortcuts.info(context, id = 7, name = "Casa da vovó", iconId = "home", rank = 2)

        assertThat(info.id).isEqualTo("local-7")
        assertThat(info.shortLabel.toString()).isEqualTo("Casa da vovó")
        assertThat(info.longLabel.toString()).isEqualTo("Casa da vovó")
        assertThat(info.rank).isEqualTo(2)
        assertThat(info.intent.action).isNotEmpty()
        assertThat(info.intent.component?.className).isEqualTo(RouteShortcutActivity::class.java.name)
        assertThat(info.intent.getLongExtra(RouteShortcutActivity.EXTRA_LOCATION_ID, -1)).isEqualTo(7L)
    }

    @Test
    fun favoritoFixadoMantemNoRefreshOMesmoRankQueTemNosDinamicos() {
        val favoritos = listOf(place(1, "Paulista"), place(3, "Aeroporto"), place(4, "Trabalho"))
        val naoFavorito = place(6, "Mercado")
        val plan = ShortcutPlan(
            dynamic = favoritos,
            pinnedToRefresh = listOf(favoritos[2], naoFavorito),
            pinnedToDisable = emptyList(),
        )

        val infos = LauncherShortcuts.infosFor(context, plan)

        assertThat(infos.dynamic.map { it.id to it.rank })
            .containsExactly("local-1" to 0, "local-3" to 1, "local-4" to 2).inOrder()
        // O Trabalho está fixado e é o terceiro dos dinâmicos: no refresh continua o terceiro (rank 2, e não 0).
        assertThat(infos.pinned.first { it.id == "local-4" }.rank).isEqualTo(2)
        assertThat(infos.pinned.map { it.id }).containsExactly("local-4", "local-6").inOrder()
    }

    private fun place(id: Long, name: String) = Location(
        id = id, name = name, mapsUrl = "https://www.google.com/maps/place/$name", destination = name,
        latitude = null, longitude = null, iconId = "other", createdAt = 0, updatedAt = 0,
    )

    @Test
    fun oDestinoDosAtalhosExisteNoManifestoENaoEExportado() {
        val resolved = context.packageManager.resolveActivity(
            RouteShortcutActivity.intent(context, 1),
            PackageManager.MATCH_DEFAULT_ONLY,
        )

        assertThat(resolved).isNotNull()
        assertThat(resolved!!.activityInfo.exported).isFalse()
    }

    @Test
    fun oLimiteDeAtalhosDinamicosRespeitaOTetoEOSistema() {
        val limit = LauncherShortcuts.dynamicLimit(context)

        assertThat(limit).isAtMost(PlanShortcutsUseCase.MAX_DYNAMIC)
        assertThat(limit).isAtMost(ShortcutManagerCompat.getMaxShortcutCountPerActivity(context))
        assertThat(limit).isAtLeast(1)
    }

    @Test
    fun iconeTemOTamanhoQueOSistemaAceitaECentroDiferenteDoFundo() {
        val size = ShortcutIcons.sizePx(context)

        IconCatalog.all.forEach { option ->
            val bitmap = ShortcutIcons.bitmap(size, option.id)

            assertThat(bitmap.width).isEqualTo(size)
            assertThat(bitmap.height).isEqualTo(size)
            assertThat(bitmap.getPixel(0, 0)).isEqualTo(ShortcutIcons.BACKGROUND)
            assertThat(bitmap.getPixel(size - 1, size - 1)).isEqualTo(ShortcutIcons.BACKGROUND)
            assertThat(hasSpriteInTheMiddle(bitmapPixels(bitmap, size), size)).isTrue()
        }
    }

    @Test
    fun iconeUsaSoCoresDaPaletaSemSuavizacao() {
        val size = ShortcutIcons.sizePx(context)
        val allowed = SPRITE_PALETTE.values.toSet() + ShortcutIcons.BACKGROUND

        IconCatalog.all.forEach { option ->
            val colors = bitmapPixels(ShortcutIcons.bitmap(size, option.id), size).toSet()

            assertThat(allowed.containsAll(colors)).isTrue()
        }
    }

    @Test
    fun iconeDeIdDesconhecidoCaiNoIconeOutros() {
        val size = ShortcutIcons.sizePx(context)

        val unknown = bitmapPixels(ShortcutIcons.bitmap(size, "icone-de-uma-versao-futura"), size)
        val other = bitmapPixels(ShortcutIcons.bitmap(size, "other"), size)

        assertThat(unknown.toList()).isEqualTo(other.toList())
    }

    private fun bitmapPixels(bitmap: android.graphics.Bitmap, size: Int) =
        IntArray(size * size).also { bitmap.getPixels(it, 0, size, 0, 0, size, size) }

    /** Alguma coisa que não é o fundo na faixa central: o sprite foi mesmo desenhado. */
    private fun hasSpriteInTheMiddle(pixels: IntArray, size: Int): Boolean {
        val row = size / 2
        return (0 until size).any { x -> pixels[row * size + x] != ShortcutIcons.BACKGROUND }
    }
}
