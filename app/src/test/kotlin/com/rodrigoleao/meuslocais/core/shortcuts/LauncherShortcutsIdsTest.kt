package com.rodrigoleao.meuslocais.core.shortcuts

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LauncherShortcutsIdsTest {

    @Test
    fun `o id do atalho carrega o id do local e volta igual`() {
        listOf(1L, 42L, Long.MAX_VALUE).forEach { id ->
            assertThat(LauncherShortcuts.locationIdOf(LauncherShortcuts.shortcutId(id))).isEqualTo(id)
        }
    }

    @Test
    fun `atalhos de locais diferentes tem ids diferentes`() {
        assertThat(LauncherShortcuts.shortcutId(1)).isNotEqualTo(LauncherShortcuts.shortcutId(2))
    }

    @Test
    fun `id que nao e nosso nao vira id de local`() {
        listOf("", "local-", "local-abc", "local--", "outro-3", "3", "LOCAL-3").forEach { foreign ->
            assertThat(LauncherShortcuts.locationIdOf(foreign)).isNull()
        }
    }
}
