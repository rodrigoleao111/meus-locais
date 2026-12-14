package com.rodrigoleao.meuslocais.domain.maps

import com.rodrigoleao.meuslocais.domain.model.Location

/** O que dá para aproveitar do texto que o Google Maps entrega pelo "Compartilhar". */
data class SharedPlace(
    /** A URL do Maps encontrada no texto, sempre com `https://`. */
    val link: String,
    /** A primeira linha do texto que não é o link, já no tamanho de um nome; `null` se o texto só tinha o link. */
    val suggestedName: String?,
)

/**
 * Lê o texto compartilhado pelo Maps, que costuma vir como "Nome do lugar\nEndereço\nhttps://maps.app.goo.gl/abc".
 * Não valida o destino (isso é feito ao salvar, com a rede quando o link é curto): só separa o link do nome.
 */
object SharedPlaceParser {

    private val WHITESPACE = Regex("""\s+""")

    /** `null` se o texto não tem nenhum link do Google Maps. */
    fun parse(text: String): SharedPlace? {
        val link = MapsUrls.extractUrl(text)?.takeIf(MapsUrls::isMapsLink) ?: return null
        val name = text.lineSequence()
            .map { line -> line.split(WHITESPACE).filter { MapsUrls.extractUrl(it) == null }.joinToString(" ").trim() }
            .firstOrNull { it.isNotEmpty() }
            ?.let(::fitName)
        return SharedPlace(link, name)
    }

    /** Corta no tamanho máximo do nome, sem deixar uma palavra partida no fim quando dá para evitar. */
    private fun fitName(name: String): String {
        val max = Location.NAME_MAX_LENGTH
        if (name.length <= max) return name
        val cut = name.take(max)
        val endsAtWordBoundary = name[max].isWhitespace()
        return (if (endsAtWordBoundary) cut else cut.substringBeforeLast(' ', cut)).trimEnd()
    }
}
