package pe.ecoscan.app.domain.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteDisposalInfo

class LocalEcoBotAnswererTest {

    private val answerer = LocalEcoBotAnswerer()

    private fun instructions(category: WasteCategory) = WasteDisposalInfo.getInstructions(category)

    // ---- Materiales ----

    @Test
    fun `responde como reciclar plastico`() {
        val answer = answerer.answer("¿Cómo reciclo una botella de plástico?")

        assertTrue(answer.contains(instructions(WasteCategory.PLASTIC)))
    }

    @Test
    fun `no distingue mayusculas ni tildes`() {
        val answer = answerer.answer("PLÁSTICO")

        assertTrue(answer.contains(instructions(WasteCategory.PLASTIC)))
    }

    @Test
    fun `una botella de vidrio es vidrio y no plastico`() {
        val answer = answerer.answer("¿Qué hago con una botella de vidrio?")

        assertTrue(answer.contains(instructions(WasteCategory.GLASS)))
    }

    @Test
    fun `una bolsa de papel es papel y no plastico`() {
        val answer = answerer.answer("¿Se recicla una bolsa de papel?")

        assertTrue(answer.contains(instructions(WasteCategory.PAPER)))
    }

    @Test
    fun `las pilas son residuos peligrosos`() {
        val answer = answerer.answer("¿Qué hago con las pilas?")

        assertTrue(answer.contains(instructions(WasteCategory.HAZARDOUS)))
        assertTrue(answer.contains("contaminan"))
    }

    @Test
    fun `una lata es metal`() {
        val answer = answerer.answer("¿Puedo reciclar latas?")

        assertTrue(answer.contains(instructions(WasteCategory.METAL)))
    }

    @Test
    fun `los restos de comida son organicos`() {
        val answer = answerer.answer("¿Qué hago con los restos de comida?")

        assertTrue(answer.contains(instructions(WasteCategory.ORGANIC)))
    }

    @Test
    fun `el aceite de cocina no se vierte al desague`() {
        val answer = answerer.answer("¿Dónde tiro el aceite de cocina usado?")

        assertTrue(answer.contains("desagüe"))
    }

    @Test
    fun `una caja de leche es tetra pak y no papel`() {
        val answer = answerer.answer("¿Dónde va una caja de leche?")

        assertTrue(answer.contains("Tetra Pak"))
    }

    // ---- Datos del usuario ----

    @Test
    fun `responde cuantos puntos tiene el usuario con su historial`() {
        val context = EcoBotContext(
            totalPoints = 120,
            totalRecords = 3,
            weeklyGoalKg = 10,
            kgLast30Days = 6.5,
            kgByCategoryLast30Days = mapOf(WasteCategory.PLASTIC to 6.5)
        )

        val answer = answerer.answer("¿Cuántos puntos tengo?", context)

        assertTrue(answer.contains("120 EcoPuntos"))
        assertTrue(answer.contains("3 registros"))
        assertTrue(answer.contains("6.5 kg"))
        assertTrue(answer.contains("meta del perfil es de 10 kg a la semana"))
    }

    @Test
    fun `que me recomiendas responde con la meta ajustada y el material previsto`() {
        val context = EcoBotContext(
            totalPoints = 120,
            totalRecords = 3,
            weeklyGoalKg = 10,
            adjustedWeeklyGoalKg = 4.0,
            predictedMaterial = WasteCategory.GLASS,
            kgLast30Days = 6.5
        )

        val answer = answerer.answer("¿Qué me recomiendas?", context)

        assertTrue(answer.contains("meta ajustada de esta semana es de 4.0 kg"))
        assertTrue(answer.contains("sueles desechar es vidrio"))
    }

    @Test
    fun `la pregunta sugerida cuantos EcoPuntos llevo responde con los datos del usuario`() {
        val context = EcoBotContext(totalPoints = 120, totalRecords = 3, kgLast30Days = 6.5)

        val answer = answerer.answer("¿Cuántos EcoPuntos llevo?", context)

        assertTrue(answer.contains("120 EcoPuntos"))
    }

    @Test
    fun `sin registros invita a escanear el primer residuo`() {
        val answer = answerer.answer("¿Cuánto he reciclado?", EcoBotContext())

        assertTrue(answer.contains("Todavía no tienes residuos registrados"))
    }

    // ---- Lugares ----

    @Test
    fun `sin puntos cercanos manda a la pestana Mapa`() {
        val answer = answerer.answer("¿Dónde hay un punto de acopio?")

        assertTrue(answer.contains("pestaña Mapa"))
    }

    @Test
    fun `con puntos cercanos los lista`() {
        val context = EcoBotContext(
            nearbyPoints = listOf(
                CollectionPoint(
                    id = "node/1",
                    name = "Punto Eco",
                    location = GeoPoint(-12.1, -77.0),
                    address = null,
                    openingHours = null,
                    acceptedMaterials = setOf(WasteCategory.PLASTIC),
                    distanceMeters = 350
                )
            )
        )

        val answer = answerer.answer("¿Dónde hay un punto de acopio cerca?", context)

        assertTrue(answer.contains("- Punto Eco (a 350 m): Plástico"))
    }

    @Test
    fun `una pregunta de material y lugar da las instrucciones y ademas el lugar`() {
        val answer = answerer.answer("¿Dónde dejo mis pilas?")

        assertTrue(answer.contains(instructions(WasteCategory.HAZARDOUS)))
        assertTrue(answer.contains("pestaña Mapa"))
    }

    // ---- Preguntas generales ----

    @Test
    fun `saluda`() {
        assertTrue(answerer.answer("Hola").contains("Soy EcoBot"))
    }

    @Test
    fun `agradece`() {
        assertTrue(answerer.answer("Gracias").contains("De nada"))
    }

    @Test
    fun `explica los colores de los contenedores`() {
        val answer = answerer.answer("¿Qué color de contenedor uso?")

        assertTrue(
            answer.contains("plástico: " + WasteDisposalInfo.getContainerColorName(WasteCategory.PLASTIC).lowercase())
        )
    }

    @Test
    fun `explica como ganar ecopuntos`() {
        assertTrue(answerer.answer("¿Cómo gano EcoPuntos?").contains("por kg"))
    }

    @Test
    fun `una pregunta fuera de tema recibe la respuesta por defecto`() {
        val answer = answerer.answer("¿Cuál es la capital de Francia?")

        assertTrue(answer.startsWith("No encontré una respuesta guardada"))
    }

    @Test
    fun `la respuesta por defecto es siempre la misma`() {
        assertEquals(
            answerer.answer("zzz qqq"),
            answerer.answer("¿Cuál es la capital de Francia?")
        )
    }
}