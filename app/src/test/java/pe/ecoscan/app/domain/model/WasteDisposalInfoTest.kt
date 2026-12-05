package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WasteDisposalInfoTest {

    @Test
    fun `getInstructions devuelve instrucciones no vacias para cada categoria`() {
        WasteCategory.entries.forEach { category ->
            val instructions = WasteDisposalInfo.getInstructions(category)
            assertEquals(true, instructions.isNotBlank())
        }
    }

    @Test
    fun `getInstructions devuelve el texto esperado por categoria`() {
        assertEquals(
            "Enjuaga, seca y aplasta el envase para reducir volumen. Deposita en el contenedor blanco.",
            WasteDisposalInfo.getInstructions(WasteCategory.PLASTIC)
        )
        assertEquals(
            "Enjuaga y retira tapas o corchos. No mezcles con cerámica o bombillas. Deposita en el contenedor gris.",
            WasteDisposalInfo.getInstructions(WasteCategory.GLASS)
        )
        assertEquals(
            "Asegúrate de que esté limpio y seco, sin grasa ni humedad. Deposita en el contenedor azul.",
            WasteDisposalInfo.getInstructions(WasteCategory.PAPER)
        )
        assertEquals(
            "Enjuaga latas y retira restos orgánicos. Aplasta si es posible. Deposita en el contenedor amarillo.",
            WasteDisposalInfo.getInstructions(WasteCategory.METAL)
        )
        assertEquals(
            "Restos de comida, cáscaras y hojas. Apto para compostaje. Deposita en el contenedor marrón.",
            WasteDisposalInfo.getInstructions(WasteCategory.ORGANIC)
        )
        assertEquals(
            "Pilas, baterías, focos, aerosoles o envases químicos. Requiere disposición especial en contenedor rojo.",
            WasteDisposalInfo.getInstructions(WasteCategory.HAZARDOUS)
        )
    }

    @Test
    fun `getContainerColorName devuelve el contenedor esperado por categoria`() {
        assertEquals("Contenedor Blanco", WasteDisposalInfo.getContainerColorName(WasteCategory.PLASTIC))
        assertEquals("Contenedor Gris", WasteDisposalInfo.getContainerColorName(WasteCategory.GLASS))
        assertEquals("Contenedor Azul", WasteDisposalInfo.getContainerColorName(WasteCategory.PAPER))
        assertEquals("Contenedor Amarillo", WasteDisposalInfo.getContainerColorName(WasteCategory.METAL))
        assertEquals("Contenedor Marrón", WasteDisposalInfo.getContainerColorName(WasteCategory.ORGANIC))
        assertEquals("Contenedor Rojo", WasteDisposalInfo.getContainerColorName(WasteCategory.HAZARDOUS))
    }

    @Test
    fun `getDefaultPoints devuelve los puntos esperados por categoria`() {
        assertEquals(15, WasteDisposalInfo.getDefaultPoints(WasteCategory.PLASTIC))
        assertEquals(20, WasteDisposalInfo.getDefaultPoints(WasteCategory.GLASS))
        assertEquals(10, WasteDisposalInfo.getDefaultPoints(WasteCategory.PAPER))
        assertEquals(25, WasteDisposalInfo.getDefaultPoints(WasteCategory.METAL))
        assertEquals(5, WasteDisposalInfo.getDefaultPoints(WasteCategory.ORGANIC))
        assertEquals(30, WasteDisposalInfo.getDefaultPoints(WasteCategory.HAZARDOUS))
    }
}
