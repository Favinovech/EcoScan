package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RedemptionCodeGeneratorTest {

    private val formatRegex = Regex("^ECO-[A-HJ-KM-NP-Z2-9]{4}-[A-HJ-KM-NP-Z2-9]{4}$")

    @Test
    fun `respeta el formato ECO-XXXX-XXXX con el alfabeto permitido`() {
        val code = RedemptionCodeGenerator.generate(Random(1))

        assertTrue(formatRegex.matches(code))
    }

    @Test
    fun `no usa caracteres que se confunden entre si`() {
        // El prefijo fijo "ECO-" sí trae una O; lo que no debe traerla es la parte
        // aleatoria del código.
        val code = RedemptionCodeGenerator.generate(Random(99))
        val randomPart = code.removePrefix("ECO-")

        listOf('0', 'O', '1', 'I', 'L').forEach { forbidden ->
            assertTrue(forbidden !in randomPart)
        }
    }

    @Test
    fun `con el mismo Random genera el mismo codigo`() {
        val first = RedemptionCodeGenerator.generate(Random(42))
        val second = RedemptionCodeGenerator.generate(Random(42))

        assertEquals(first, second)
    }

    @Test
    fun `con Random distintos genera codigos distintos`() {
        val first = RedemptionCodeGenerator.generate(Random(1))
        val second = RedemptionCodeGenerator.generate(Random(2))

        assertNotEquals(first, second)
    }
}
