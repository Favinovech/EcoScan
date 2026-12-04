package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
private const val NOW = 1_700_000_000_000L

private fun recordAgeDays(category: WasteCategory, weightKg: Double, ageDays: Long) =
    WasteRecord(id = "r", category = category, weightKg = weightKg, points = 0, recordedAt = NOW - ageDays * MILLIS_PER_DAY)

class MaterialPredictionCalculatorTest {

    @Test
    fun `lo reciente pesa mas que lo antiguo`() {
        val records = listOf(
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 0),
            recordAgeDays(WasteCategory.GLASS, weightKg = 1.9, ageDays = 14), // vida media: pesa la mitad
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 0.1, ageDays = 5) // completa el minimo de 3 registros
        )

        val prediction = calculateMaterialPrediction(records, paceKg = null, nowMillis = NOW)

        // PLASTIC: 1,0 + 0,1*0,5^(5/14) ≈ 1,078. GLASS: 1,9*0,5 = 0,95. A pesar de que GLASS
        // pesa más en bruto (1,9 vs 1,1), PLASTIC gana por ser más reciente.
        assertEquals(WasteCategory.PLASTIC, prediction.category)
        assertEquals(3, prediction.recordsInWindow)
    }

    @Test
    fun `con menos de 3 registros en 90 dias no hay prediccion`() {
        val records = listOf(
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 0),
            recordAgeDays(WasteCategory.GLASS, weightKg = 1.0, ageDays = 1)
        )

        val prediction = calculateMaterialPrediction(records, paceKg = null, nowMillis = NOW)

        assertNull(prediction.category)
        assertNull(prediction.share)
        assertEquals(2, prediction.recordsInWindow)
    }

    @Test
    fun `registros fuera de la ventana de 90 dias no cuentan para el minimo`() {
        val records = listOf(
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 0),
            recordAgeDays(WasteCategory.GLASS, weightKg = 1.0, ageDays = 1),
            recordAgeDays(WasteCategory.PAPER, weightKg = 1.0, ageDays = 91) // fuera de la ventana
        )

        val prediction = calculateMaterialPrediction(records, paceKg = null, nowMillis = NOW)

        assertNull(prediction.category)
        assertEquals(2, prediction.recordsInWindow)
    }

    @Test
    fun `con una sola categoria su participacion es 1`() {
        val records = listOf(
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 0),
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 2.0, ageDays = 10),
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 3.0, ageDays = 20)
        )

        val prediction = calculateMaterialPrediction(records, paceKg = null, nowMillis = NOW)

        assertEquals(WasteCategory.PLASTIC, prediction.category)
        assertEquals(1.0f, prediction.share!!, 0.0001f)
    }

    @Test
    fun `el pronostico es el ritmo recibido`() {
        val records = listOf(
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 0),
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 1),
            recordAgeDays(WasteCategory.PLASTIC, weightKg = 1.0, ageDays = 2)
        )

        val conRitmo = calculateMaterialPrediction(records, paceKg = 3.5, nowMillis = NOW)
        assertEquals(3.5, conRitmo.forecastKg!!, 0.0001)

        val sinRitmo = calculateMaterialPrediction(records, paceKg = null, nowMillis = NOW)
        assertNull(sinRitmo.forecastKg)
    }
}
