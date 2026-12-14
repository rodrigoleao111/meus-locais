package com.rodrigoleao.meuslocais.domain.maps

/** O destino identificado dentro de um link do Maps. Sempre traz [destination], coordenadas ou ambos. */
data class ParsedDestination(
    /** Texto do lugar/endereço ou "lat,lng" quando só há coordenadas. */
    val destination: String,
    val latitude: Double?,
    val longitude: Double?,
)

/**
 * Interpreta uma URL **longa** do Google Maps e extrai o destino.
 *
 * Ordem de confiança (do mais ao menos preciso):
 * 1. `!3d<lat>!4d<lng>` no trecho `data=` — a posição exata do pin do lugar;
 * 2. parâmetros explícitos de destino: `destination`, `daddr`, `q`, `query`;
 * 3. o nome/endereço no caminho `/place/<nome>/`, `/search/<texto>/` ou `/dir/<origem>/<destino>/`;
 * 4. `@lat,lng` — só quando o caminho é de um lugar (`/place/`), porque aí o mapa abre centrado nele.
 *
 * Um link que só mostra uma região do mapa (`/maps/@lat,lng,15z`) NÃO identifica um destino e é recusado.
 */
object MapsLinkParser {

    private val PIN = Regex("""!3d(-?\d+(?:\.\d+)?)!4d(-?\d+(?:\.\d+)?)""")
    private val COORDINATES = Regex("""^\s*(-?\d{1,2}(?:\.\d+)?)\s*,\s*(-?\d{1,3}(?:\.\d+)?)\s*$""")

    /** @return o destino, ou `null` se a URL não for do Maps ou não identificar um destino com segurança. */
    fun parse(url: String): ParsedDestination? {
        val parts = MapsUrls.parse(MapsUrls.unwrapConsent(url)) ?: return null
        if (!MapsUrls.isLong(parts)) return null

        val segments = parts.path.split('/').filter { it.isNotEmpty() }
        val afterMaps = if ("maps" in segments) segments.drop(segments.indexOf("maps") + 1) else segments
        val pin = lastPin(parts.path)
        val rest = afterMaps.drop(1)

        return when (afterMaps.firstOrNull()) {
            "place" -> fromPlacePath(rest, pin)
            "search" -> fromTextSegment(rest.lastTextSegment(), pin)
            "dir" -> fromTextSegment(rest.lastTextSegment(), pin)
            else -> null
        } ?: fromQuery(parts.query, pin)
    }

    private fun fromPlacePath(rest: List<String>, pin: Pair<Double, Double>?): ParsedDestination? {
        val name = rest.lastTextSegment()?.let(MapsUrls::decode)?.trim()?.takeIf { it.isNotEmpty() }
        val viewport = rest.firstOrNull { it.startsWith("@") }?.let(::parseViewport)
        val coordinates = pin ?: viewport
        return build(name, coordinates)
    }

    private fun fromTextSegment(segment: String?, pin: Pair<Double, Double>?): ParsedDestination? =
        build(segment?.let(MapsUrls::decode)?.trim(), pin)

    private fun fromQuery(query: Map<String, String>, pin: Pair<Double, Double>?): ParsedDestination? {
        val value = listOf("destination", "daddr", "q", "query")
            .firstNotNullOfOrNull { key -> query[key]?.trim()?.takeIf { it.isNotEmpty() } }
        return build(value?.removePrefix("loc:"), pin)
    }

    /** Junta texto e coordenadas num resultado; devolve `null` se nada identificar o destino. */
    private fun build(text: String?, coordinates: Pair<Double, Double>?): ParsedDestination? {
        val clean = text?.takeIf { it.isNotBlank() && !it.startsWith("place_id:", ignoreCase = true) }
        val coords = coordinates ?: clean?.let(::parseCoordinates)
        return when {
            coords != null -> ParsedDestination(
                destination = clean ?: "${coords.first},${coords.second}",
                latitude = coords.first,
                longitude = coords.second,
            )
            clean != null -> ParsedDestination(clean, null, null)
            else -> null
        }
    }

    /** O pin do lugar. Quando há vários pares, vale o último (o do lugar selecionado). */
    private fun lastPin(path: String): Pair<Double, Double>? =
        PIN.findAll(path).lastOrNull()?.let { match ->
            coordinatesOrNull(match.groupValues[1].toDouble(), match.groupValues[2].toDouble())
        }

    private fun parseViewport(segment: String): Pair<Double, Double>? {
        val numbers = segment.removePrefix("@").split(',')
        val lat = numbers.getOrNull(0)?.toDoubleOrNull() ?: return null
        val lng = numbers.getOrNull(1)?.toDoubleOrNull() ?: return null
        return coordinatesOrNull(lat, lng)
    }

    private fun parseCoordinates(text: String): Pair<Double, Double>? {
        val m = COORDINATES.matchEntire(text) ?: return null
        return coordinatesOrNull(m.groupValues[1].toDouble(), m.groupValues[2].toDouble())
    }

    private fun coordinatesOrNull(lat: Double, lng: Double): Pair<Double, Double>? =
        if (lat in -90.0..90.0 && lng in -180.0..180.0) lat to lng else null

    /** Último segmento que é texto (ignora `@lat,lng,zoom` e `data=...`). */
    private fun List<String>.lastTextSegment(): String? =
        lastOrNull { !it.startsWith("@") && !it.startsWith("data=") }
}
