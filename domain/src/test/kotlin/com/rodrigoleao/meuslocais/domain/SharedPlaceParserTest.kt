package com.rodrigoleao.meuslocais.domain

import com.google.common.truth.Truth.assertThat
import com.rodrigoleao.meuslocais.domain.maps.SharedPlaceParser
import com.rodrigoleao.meuslocais.domain.model.Location
import org.junit.Test

class SharedPlaceParserTest {

    private val shortLink = "https://maps.app.goo.gl/AbCdEf123"

    @Test
    fun `nome na primeira linha e link na ultima`() {
        val place = SharedPlaceParser.parse("Parque Ibirapuera\n$shortLink")

        assertThat(place?.link).isEqualTo(shortLink)
        assertThat(place?.suggestedName).isEqualTo("Parque Ibirapuera")
    }

    @Test
    fun `o endereco entre o nome e o link nao vira nome`() {
        val place = SharedPlaceParser.parse("Parque Ibirapuera\nAv. Pedro Álvares Cabral - Vila Mariana\n$shortLink")

        assertThat(place?.suggestedName).isEqualTo("Parque Ibirapuera")
    }

    @Test
    fun `nome e link na mesma linha`() {
        val place = SharedPlaceParser.parse("Parque Ibirapuera $shortLink")

        assertThat(place?.link).isEqualTo(shortLink)
        assertThat(place?.suggestedName).isEqualTo("Parque Ibirapuera")
    }

    @Test
    fun `texto so com o link nao sugere nome`() {
        val place = SharedPlaceParser.parse(shortLink)

        assertThat(place?.link).isEqualTo(shortLink)
        assertThat(place?.suggestedName).isNull()
    }

    @Test
    fun `espacos e linhas em branco em volta sao ignorados`() {
        val place = SharedPlaceParser.parse("\n  Casa da Vovó  \n\n$shortLink\n")

        assertThat(place?.suggestedName).isEqualTo("Casa da Vovó")
    }

    @Test
    fun `link sem https ganha o esquema`() {
        val place = SharedPlaceParser.parse("Mercado\nmaps.app.goo.gl/AbCdEf123")

        assertThat(place?.link).isEqualTo(shortLink)
        assertThat(place?.suggestedName).isEqualTo("Mercado")
    }

    @Test
    fun `link longo do Maps tambem e aceito`() {
        val long = "https://www.google.com/maps/place/Parque+Ibirapuera/@-23.58,-46.65,17z"

        val place = SharedPlaceParser.parse("Parque Ibirapuera\n$long")

        assertThat(place?.link).isEqualTo(long)
    }

    @Test
    fun `nome comprido e cortado numa palavra inteira`() {
        val place = SharedPlaceParser.parse("Aeroporto Internacional de Congonhas\n$shortLink")

        assertThat(place?.suggestedName).isEqualTo("Aeroporto Internacional")
    }

    @Test
    fun `nome que termina exatamente no limite e mantido`() {
        val name = "A".repeat(Location.NAME_MAX_LENGTH - 5) + " Casa"
        assertThat(name).hasLength(Location.NAME_MAX_LENGTH)

        val place = SharedPlaceParser.parse("$name\n$shortLink")

        assertThat(place?.suggestedName).isEqualTo(name)
    }

    @Test
    fun `palavra unica maior que o limite e cortada no limite`() {
        val place = SharedPlaceParser.parse("${"B".repeat(40)}\n$shortLink")

        assertThat(place?.suggestedName).isEqualTo("B".repeat(Location.NAME_MAX_LENGTH))
    }

    @Test
    fun `um link que nao e do Maps antes do link do Maps nao atrapalha`() {
        val place = SharedPlaceParser.parse("Veja https://exemplo.com/blog\nParque\n$shortLink")

        assertThat(place?.link).isEqualTo(shortLink)
        assertThat(place?.suggestedName).isEqualTo("Veja")
    }

    @Test
    fun `texto sem link do Maps nao e um lugar compartilhado`() {
        assertThat(SharedPlaceParser.parse("oi, tudo bem?")).isNull()
        assertThat(SharedPlaceParser.parse("https://exemplo.com/blog")).isNull()
        assertThat(SharedPlaceParser.parse("")).isNull()
    }
}
