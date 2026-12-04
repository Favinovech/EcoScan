package pe.ecoscan.app.domain.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo
import pe.ecoscan.app.domain.model.WasteRecord

class EcoBotPromptTest {

    private fun msg(id: Long, role: ChatRole, text: String) =
        ChatMessage(id = id, role = role, text = text, createdAt = id)

    private val fullContext = EcoBotContext(
        userName = "Francis Ramos",
        district = "Miraflores",
        location = GeoPoint(-12.1219, -77.0297),
        totalPoints = 120,
        totalRecords = 4,
        weeklyGoalKg = 10,
        adjustedWeeklyGoalKg = 6.0,
        predictedMaterial = WasteCategory.PLASTIC,
        kgLast30Days = 6.5,
        kgByCategoryLast30Days = mapOf(WasteCategory.GLASS to 2.5, WasteCategory.PLASTIC to 4.0),
        recentRecords = listOf(WasteRecord("1", WasteCategory.PLASTIC, 1.5, 22, 1_700_000_000_000L))
    )

    // ---- Instrucciones fijas ----

    @Test
    fun `las instrucciones presentan a EcoBot y limitan el tema al reciclaje`() {
        val instruction = EcoBotPrompt.systemInstruction

        assertTrue(instruction.contains("EcoBot"))
        assertTrue(instruction.contains("Perú"))
        assertTrue(instruction.contains("solo sobre reciclaje"))
        assertTrue(instruction.contains("sin Markdown"))
    }

    @Test
    fun `las instrucciones incluyen el contenedor de cada material tal como lo muestra la app`() {
        val instruction = EcoBotPrompt.systemInstruction

        WasteCategory.entries.forEach { category ->
            val expected = "${category.displayName.lowercase()}: " +
                    WasteDisposalInfo.getContainerColorName(category).lowercase()
            assertTrue("Falta: $expected", instruction.contains(expected))
        }
    }

    // ---- Datos del usuario ----

    @Test
    fun `el bloque de contexto incluye perfil, ubicacion aproximada e historial`() {
        val block = EcoBotPrompt.contextBlock(fullContext)

        assertTrue(block.contains("Nombre: Francis"))
        assertFalse("Solo el nombre de pila", block.contains("Ramos"))
        assertTrue(block.contains("Distrito: Miraflores"))
        assertTrue(block.contains("Ubicación aproximada: -12.12, -77.03"))
        assertTrue(block.contains("EcoPuntos acumulados: 120 (4 registros)"))
        assertTrue(block.contains("Meta del perfil: 10 kg a la semana"))
        assertTrue(block.contains("Meta ajustada de esta semana (según tu ritmo reciente): 6.0 kg"))
        assertTrue(block.contains("Material que más suele desechar: Plástico"))
        assertTrue(block.contains("Reciclado en los últimos 30 días: 6.5 kg"))
        assertTrue(block.contains("Plástico 4.0 kg, Vidrio 2.5 kg"))
        assertTrue(block.contains("Plástico 1.5 kg"))
    }

    @Test
    fun `la ubicacion se redondea y nunca se envian las coordenadas exactas`() {
        val block = EcoBotPrompt.contextBlock(fullContext)

        assertFalse(block.contains("-12.1219"))
        assertFalse(block.contains("-77.0297"))
    }

    @Test
    fun `sin ubicacion ni registros el bloque lo dice`() {
        val block = EcoBotPrompt.contextBlock(EcoBotContext())

        assertTrue(block.contains("Ubicación: no disponible"))
        assertTrue(block.contains("Todavía no ha registrado residuos."))
        assertFalse(block.contains("Puntos de acopio cercanos"))
    }

    @Test
    fun `los puntos de acopio cercanos se listan con distancia, materiales, horario y direccion`() {
        val context = EcoBotContext(
            nearbyPoints = listOf(
                CollectionPoint(
                    id = "node/1",
                    name = "Punto Eco",
                    location = GeoPoint(-12.1, -77.0),
                    address = "Av. Larco 345",
                    openingHours = "Mo-Fr 09:00-18:00",
                    acceptedMaterials = linkedSetOf(WasteCategory.PLASTIC, WasteCategory.GLASS),
                    distanceMeters = 350
                )
            )
        )

        val block = EcoBotPrompt.contextBlock(context)

        assertTrue(block.contains("Puntos de acopio cercanos:"))
        assertTrue(
            block.contains(
                "- Punto Eco (a 350 m): Plástico, Vidrio; horario: Mo-Fr 09:00-18:00; dirección: Av. Larco 345"
            )
        )
    }

    // ---- Turnos de la conversación ----

    @Test
    fun `sin historial hay un solo turno del usuario con la pregunta y sus datos`() {
        val turns = EcoBotPrompt.buildTurns(emptyList(), "¿Cómo reciclo vidrio?", fullContext)

        assertEquals(1, turns.size)
        assertEquals(EcoBotPrompt.ROLE_USER, turns[0].role)
        assertTrue(turns[0].text.contains("Pregunta del usuario: ¿Cómo reciclo vidrio?"))
        assertTrue(turns[0].text.contains("Distrito: Miraflores"))
    }

    @Test
    fun `el historial se envia como turnos alternados y termina con la pregunta nueva`() {
        val history = listOf(
            msg(1, ChatRole.USER, "hola"),
            msg(2, ChatRole.BOT, "¡Hola! ¿En qué te ayudo?")
        )

        val turns = EcoBotPrompt.buildTurns(history, "¿Y el papel?", EcoBotContext())

        assertEquals(
            listOf(EcoBotPrompt.ROLE_USER, EcoBotPrompt.ROLE_MODEL, EcoBotPrompt.ROLE_USER),
            turns.map { it.role }
        )
        assertEquals("hola", turns[0].text)
        assertEquals("¡Hola! ¿En qué te ayudo?", turns[1].text)
    }

    @Test
    fun `los mensajes del bot que estan antes del primer mensaje del usuario se descartan`() {
        val history = listOf(
            msg(1, ChatRole.BOT, "mensaje inicial"),
            msg(2, ChatRole.USER, "hola"),
            msg(3, ChatRole.BOT, "respuesta")
        )

        val turns = EcoBotPrompt.buildTurns(history, "otra duda", EcoBotContext())

        assertEquals(EcoBotPrompt.ROLE_USER, turns.first().role)
        assertEquals("hola", turns.first().text)
    }

    @Test
    fun `los mensajes seguidos del mismo autor se unen en un solo turno`() {
        val history = listOf(
            msg(1, ChatRole.USER, "primera"),
            msg(2, ChatRole.USER, "segunda"),
            msg(3, ChatRole.BOT, "respuesta")
        )

        val turns = EcoBotPrompt.buildTurns(history, "tercera", EcoBotContext())

        assertEquals("primera\nsegunda", turns[0].text)
        assertEquals(EcoBotPrompt.ROLE_MODEL, turns[1].role)
    }

    @Test
    fun `una pregunta anterior sin respuesta se une con la pregunta nueva`() {
        val history = listOf(msg(1, ChatRole.USER, "pregunta sin respuesta"))

        val turns = EcoBotPrompt.buildTurns(history, "pregunta nueva", EcoBotContext())

        assertEquals(1, turns.size)
        assertTrue(turns[0].text.startsWith("pregunta sin respuesta"))
        assertTrue(turns[0].text.contains("Pregunta del usuario: pregunta nueva"))
    }

    @Test
    fun `solo se envian los ultimos mensajes del historial`() {
        // 14 mensajes alternados que empiezan con el usuario: se usan los últimos 10.
        val history = (0 until 14).map { index ->
            msg(index.toLong(), if (index % 2 == 0) ChatRole.USER else ChatRole.BOT, "mensaje $index")
        }

        val turns = EcoBotPrompt.buildTurns(history, "pregunta", EcoBotContext())

        // 10 mensajes del historial + la pregunta nueva.
        assertEquals(EcoBotPrompt.MAX_HISTORY_MESSAGES + 1, turns.size)
        assertEquals("mensaje 4", turns.first().text)
        assertEquals(EcoBotPrompt.ROLE_USER, turns.last().role)
    }
}