package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.maps.MapsLinkParser
import com.rodrigoleao.meuslocais.domain.maps.MapsUrls
import org.junit.Test

class MapsLinkParserTest {

    @Test
    fun `place com pin usa as coordenadas do pin e nao as do viewport`() {
        val url = "https://www.google.com/maps/place/Parque+Ibirapuera/@-23.5874162,-46.6576336,17z/" +
            "data=!3m1!4b1!4m6!3m5!1s0x94ce59c8da0aa315:0xd59f9431f2c9776a!8m2!3d-23.5873788!4d-46.6573795!16zL20vMDQ0Mjk?entry=ttu"

        val result = MapsLinkParser.parse(url)!!

        assertThat(result.destination).isEqualTo("Parque Ibirapuera")
        assertThat(result.latitude).isEqualTo(-23.5873788)
        assertThat(result.longitude).isEqualTo(-46.6573795)
    }

    @Test
    fun `place com varios pares de pin usa o ultimo`() {
        val url = "https://www.google.com/maps/place/Casa/@-1.0,-2.0,17z/data=!8m2!3d-10.5!4d-20.5!9m1!8m2!3d-23.5!4d-46.6"

        val result = MapsLinkParser.parse(url)!!

        assertThat(result.latitude).isEqualTo(-23.5)
        assertThat(result.longitude).isEqualTo(-46.6)
    }

    @Test
    fun `place sem pin usa o viewport e decodifica acentos do endereco`() {
        val url = "https://www.google.com/maps/place/Av.+Paulista,+1578+-+Bela+Vista,+S%C3%A3o+Paulo+-+SP,+01310-200/@-23.5613,-46.656,17z"

        val result = MapsLinkParser.parse(url)!!

        assertThat(result.destination).isEqualTo("Av. Paulista, 1578 - Bela Vista, São Paulo - SP, 01310-200")
        assertThat(result.latitude).isEqualTo(-23.5613)
        assertThat(result.longitude).isEqualTo(-46.656)
    }

    @Test
    fun `parametro q com coordenadas`() {
        val result = MapsLinkParser.parse("https://www.google.com/maps?q=-23.5505,-46.6333")!!

        assertThat(result.latitude).isEqualTo(-23.5505)
        assertThat(result.longitude).isEqualTo(-46.6333)
        assertThat(result.destination).isEqualTo("-23.5505,-46.6333")
    }

    @Test
    fun `parametro q com prefixo loc`() {
        val result = MapsLinkParser.parse("https://maps.google.com/?q=loc:-23.55,-46.63")!!

        assertThat(result.latitude).isEqualTo(-23.55)
        assertThat(result.longitude).isEqualTo(-46.63)
    }

    @Test
    fun `parametro q com texto em maps google com br`() {
        val result = MapsLinkParser.parse("https://maps.google.com.br/?q=Torre+Eiffel")!!

        assertThat(result.destination).isEqualTo("Torre Eiffel")
        assertThat(result.latitude).isNull()
        assertThat(result.longitude).isNull()
    }

    @Test
    fun `url oficial de busca com query`() {
        val url = "https://www.google.com/maps/search/?api=1&query=Museu%20do%20Louvre&query_place_id=ChIJLU7jZClu5kcR4PcOOO6p3I0"

        assertThat(MapsLinkParser.parse(url)!!.destination).isEqualTo("Museu do Louvre")
    }

    @Test
    fun `url oficial de busca com query em coordenadas`() {
        val result = MapsLinkParser.parse("https://www.google.com/maps/search/?api=1&query=-23.5%2C-46.6")!!

        assertThat(result.latitude).isEqualTo(-23.5)
        assertThat(result.longitude).isEqualTo(-46.6)
    }

    @Test
    fun `url oficial de direcoes usa o destination`() {
        val result = MapsLinkParser.parse("https://www.google.com/maps/dir/?api=1&destination=-23.55,-46.63&travelmode=walking")!!

        assertThat(result.latitude).isEqualTo(-23.55)
        assertThat(result.longitude).isEqualTo(-46.63)
    }

    @Test
    fun `dir por caminho usa o ultimo segmento de texto como destino`() {
        val url = "https://www.google.com/maps/dir/Minha+casa/Aeroporto+de+Congonhas/@-23.6,-46.6,13z/data=!4m2!4m1!3e0"

        assertThat(MapsLinkParser.parse(url)!!.destination).isEqualTo("Aeroporto de Congonhas")
    }

    @Test
    fun `link que so mostra uma regiao do mapa nao identifica destino`() {
        assertThat(MapsLinkParser.parse("https://www.google.com/maps/@-23.5505,-46.6333,15z")).isNull()
    }

    @Test
    fun `place_id sem coordenadas nao identifica destino`() {
        assertThat(MapsLinkParser.parse("https://www.google.com/maps/place/?q=place_id:ChIJabc123")).isNull()
    }

    @Test
    fun `dominio que nao e do google nao e interpretado`() {
        assertThat(MapsLinkParser.parse("https://example.com/maps/place/Casa/@-23.5,-46.6,17z")).isNull()
        assertThat(MapsLinkParser.parse("https://notgoogle.com/maps/place/Casa")).isNull()
        assertThat(MapsLinkParser.parse("https://www.google.com/search?q=casa")).isNull()
    }

    @Test
    fun `coordenadas fora da faixa valida sao ignoradas`() {
        val result = MapsLinkParser.parse("https://www.google.com/maps/place/Casa/@95.0,-46.6,17z")!!

        assertThat(result.destination).isEqualTo("Casa")
        assertThat(result.latitude).isNull()
    }

    @Test
    fun `link embrulhado na pagina de consentimento e desembrulhado`() {
        val url = "https://consent.google.com/m?continue=https%3A%2F%2Fwww.google.com%2Fmaps%2Fplace%2FPraia%2Bde%2BCopacabana%2F%40-22.97%2C-43.18%2C15z&gl=BR"

        val result = MapsLinkParser.parse(url)!!

        assertThat(result.destination).isEqualTo("Praia de Copacabana")
        assertThat(result.latitude).isEqualTo(-22.97)
    }

    @Test
    fun `sequencia percent invalida nao derruba o parser`() {
        val result = MapsLinkParser.parse("https://www.google.com/maps?q=100%+certo")

        assertThat(result).isNotNull()
    }

    // --- Formatos reais: URLs em que links curtos do Maps (maps.app.goo.gl) desembocaram em dezembro/2026 ---

    @Test
    fun `link curto resolvido para search com coordenadas no caminho`() {
        // O formato é o que um link curto real devolveu; as coordenadas são as da Times Square.
        val url = "https://www.google.com/maps/search/40.758896,+-73.985130?entry=tts&g_ep=EgoyMDI1MDEyOS4xIPu8ASoASAFQAw%3D%3D"

        val result = MapsLinkParser.parse(url)!!

        assertThat(result.latitude).isEqualTo(40.758896)
        assertThat(result.longitude).isEqualTo(-73.985130)
    }

    @Test
    fun `link curto resolvido para maps com q em texto de endereco`() {
        val url = "https://www.google.com/maps?q=Seattle%E2%80%93Tacoma+Int'l+Airport+(SEA),+17801+International+Blvd,+SeaTac,+WA+98158,+United+States" +
            "&ftid=0x5490435542eafefd:0x99d3d9c4c7dc37b7&entry=gps&lucs=,94224825,94227247&g_ep=CAISDTYuMTI0LjEuNzM0NDAYACCenQoqYyw5"

        val result = MapsLinkParser.parse(url)!!

        assertThat(result.destination).isEqualTo("Seattle–Tacoma Int'l Airport (SEA), 17801 International Blvd, SeaTac, WA 98158, United States")
        assertThat(result.latitude).isNull()
    }

    // --- MapsUrls ---

    @Test
    fun `reconhece links encurtados e longos`() {
        assertThat(MapsUrls.isShortLink("https://maps.app.goo.gl/AbCdEf123")).isTrue()
        assertThat(MapsUrls.isShortLink("https://goo.gl/maps/xyz")).isTrue()
        assertThat(MapsUrls.isShortLink("https://goo.gl/outracoisa")).isFalse()
        assertThat(MapsUrls.isShortLink("https://www.google.com/maps/place/Casa")).isFalse()
        assertThat(MapsUrls.isMapsLink("https://goo.gl/outracoisa")).isFalse()
        assertThat(MapsUrls.isMapsLink("https://www.google.com/maps/place/Casa")).isTrue()
        assertThat(MapsUrls.isMapsLink("https://maps.google.com/?q=casa")).isTrue()
        assertThat(MapsUrls.isMapsLink("https://example.com")).isFalse()
    }

    @Test
    fun `extrai a url do texto de compartilhamento do Maps`() {
        val shared = "Parque Ibirapuera\nhttps://maps.app.goo.gl/AbCdEf123"

        assertThat(MapsUrls.extractUrl(shared)).isEqualTo("https://maps.app.goo.gl/AbCdEf123")
    }

    @Test
    fun `aceita link sem o esquema https`() {
        assertThat(MapsUrls.extractUrl("maps.app.goo.gl/AbCdEf123")).isEqualTo("https://maps.app.goo.gl/AbCdEf123")
        assertThat(MapsUrls.extractUrl("www.google.com/maps/place/Casa")).isEqualTo("https://www.google.com/maps/place/Casa")
    }

    @Test
    fun `prefere a url do Maps quando ha mais de uma no texto`() {
        val text = "veja https://example.com e tambem https://maps.app.goo.gl/xyz"

        assertThat(MapsUrls.extractUrl(text)).isEqualTo("https://maps.app.goo.gl/xyz")
    }

    @Test
    fun `texto sem url devolve null`() {
        assertThat(MapsUrls.extractUrl("so um texto qualquer")).isNull()
    }
}
