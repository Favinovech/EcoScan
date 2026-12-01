package pe.ecoscan.app.domain.chat

import java.text.Normalizer

// Utilidades para interpretar el texto de una pregunta sin depender de tildes ni mayúsculas.
object QuestionText {

    private val DIACRITICS = Regex("\\p{Mn}+")
    private val NON_WORD = Regex("[^a-z0-9 ]")

    // Palabras que indican que el usuario pregunta por lugares donde llevar sus residuos.
    private val PLACE_WORDS = listOf(
        "donde", "cerca", "punto de acopio", "puntos de acopio", "acopio", "mapa",
        "llevar", "depositar", "entregar", "dejar"
    )

    // "¿Dónde reciclo?" -> "donde reciclo": minúsculas, sin tildes ni signos.
    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")
            .replace(NON_WORD, " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun tokens(normalized: String): List<String> =
        normalized.split(' ').filter { it.isNotEmpty() }

    // Un término de una palabra coincide con una palabra de la pregunta si es igual o, cuando
    // tiene 4 letras o más, si la pregunta usa una variante ("botella" -> "botellas").
    // Los términos con espacios (frases) se buscan dentro del texto completo.
    fun matches(normalized: String, tokens: List<String>, term: String): Boolean =
        if (term.contains(' ')) {
            normalized.contains(term)
        } else {
            tokens.any { it == term || (term.length >= 4 && it.startsWith(term)) }
        }

    fun asksAboutPlaces(question: String): Boolean {
        val normalized = normalize(question)
        val tokens = tokens(normalized)
        return PLACE_WORDS.any { matches(normalized, tokens, it) }
    }
}