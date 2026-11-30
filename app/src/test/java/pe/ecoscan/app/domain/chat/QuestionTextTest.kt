package pe.ecoscan.app.domain.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionTextTest {

    @Test
    fun `normalize quita tildes, signos y mayusculas`() {
        assertEquals("donde reciclo las pilas", QuestionText.normalize("¿Dónde RECICLO las pilas?"))
    }

    @Test
    fun `normalize junta los espacios repetidos`() {
        assertEquals("como reciclar papel", QuestionText.normalize("  Cómo   reciclar   papel!!  "))
    }

    @Test
    fun `una palabra de cuatro letras o mas coincide con sus variantes`() {
        val normalized = QuestionText.normalize("Reciclo botellas de vidrio")

        assertTrue(QuestionText.matches(normalized, QuestionText.tokens(normalized), "botella"))
    }

    @Test
    fun `una palabra corta solo coincide si es exacta`() {
        val normalized = QuestionText.normalize("Vendo petroleo")

        assertFalse(QuestionText.matches(normalized, QuestionText.tokens(normalized), "pet"))
    }

    @Test
    fun `una frase se busca dentro del texto completo`() {
        val normalized = QuestionText.normalize("Tengo una caja de leche vacia")

        assertTrue(QuestionText.matches(normalized, QuestionText.tokens(normalized), "caja de leche"))
    }

    @Test
    fun `detecta las preguntas sobre lugares`() {
        assertTrue(QuestionText.asksAboutPlaces("¿Dónde dejo mis pilas?"))
        assertTrue(QuestionText.asksAboutPlaces("¿Hay puntos de acopio cerca?"))
        assertTrue(QuestionText.asksAboutPlaces("Quiero llevar vidrio"))
    }

    @Test
    fun `una pregunta sobre como reciclar no es sobre lugares`() {
        assertFalse(QuestionText.asksAboutPlaces("¿Cómo reciclo una botella?"))
    }
}