package pe.ecoscan.app.domain.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeakableTextTest {

    @Test
    fun `quita los asteriscos de negrita`() {
        assertEquals("Plástico: enjuágalo", toSpeakableText("**Plástico**: enjuágalo"))
    }

    @Test
    fun `quita las viñetas al inicio de cada linea`() {
        assertEquals("uno\ndos", toSpeakableText("- uno\n- dos"))
    }

    @Test
    fun `un enlace se lee solo con su texto`() {
        assertEquals("Mapa", toSpeakableText("[Mapa](https://ejemplo.com)"))
    }

    @Test
    fun `quita titulos y comillas invertidas`() {
        assertEquals("Título con codigo", toSpeakableText("# Título con `codigo`"))
    }

    @Test
    fun `un guion en medio de una frase no se toca`() {
        assertEquals("Ahorras 5 kg - o mas", toSpeakableText("Ahorras 5 kg - o mas"))
    }

    @Test
    fun `un texto vacio sigue vacio`() {
        assertEquals("", toSpeakableText("   "))
    }
}