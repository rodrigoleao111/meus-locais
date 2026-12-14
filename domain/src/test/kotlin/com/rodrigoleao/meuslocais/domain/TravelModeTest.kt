package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.model.TravelMode
import org.junit.Test

class TravelModeTest {

    @Test
    fun `o padrao e ir de carro`() {
        assertThat(TravelMode.DEFAULT).isEqualTo(TravelMode.DRIVING)
    }

    @Test
    fun `os ids sao os valores que o Maps aceita no travelmode`() {
        assertThat(TravelMode.entries.map { it.id })
            .containsExactly("driving", "walking", "transit", "bicycling")
            .inOrder()
    }

    @Test
    fun `cada id volta para o seu modo`() {
        TravelMode.entries.forEach { mode ->
            assertThat(TravelMode.fromId(mode.id)).isEqualTo(mode)
        }
    }

    @Test
    fun `id ausente ou desconhecido volta ao padrao`() {
        assertThat(TravelMode.fromId(null)).isEqualTo(TravelMode.DEFAULT)
        assertThat(TravelMode.fromId("")).isEqualTo(TravelMode.DEFAULT)
        assertThat(TravelMode.fromId("flying")).isEqualTo(TravelMode.DEFAULT)
        assertThat(TravelMode.fromId("WALKING")).isEqualTo(TravelMode.DEFAULT)
    }
}
