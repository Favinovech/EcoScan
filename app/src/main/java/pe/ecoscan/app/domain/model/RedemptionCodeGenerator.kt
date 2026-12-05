package pe.ecoscan.app.domain.model

import kotlin.random.Random

// Código de canje legible en voz alta en un punto de acopio: ECO-XXXX-XXXX, sin los
// caracteres que se confunden entre sí (0/O, 1/I/L quedan fuera del alfabeto). El mismo
// alfabeto y formato los valida firestore.rules con una expresión regular.
object RedemptionCodeGenerator {
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private const val BLOCK_LENGTH = 4
    private const val BLOCK_COUNT = 2

    fun generate(random: Random = Random): String {
        val blocks = (1..BLOCK_COUNT).map { randomBlock(random) }
        return "ECO-${blocks.joinToString("-")}"
    }

    private fun randomBlock(random: Random): String =
        (1..BLOCK_LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
}
