package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

private val LIMA = ZoneId.of("America/Lima")

private fun limaMillis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long =
    ZonedDateTime.of(year, month, day, hour, minute, 0, 0, LIMA).toInstant().toEpochMilli()

private fun record(weightKg: Double, recordedAt: Long) =
    WasteRecord(id = "r", category = WasteCategory.PLASTIC, weightKg = weightKg, points = 0, recordedAt = recordedAt)

class RecyclingPaceCalculatorTest {

    @Test
    fun `domingo 23h30 y lunes 00h30 caen en semanas distintas`() {
        // 2026-01-04 es domingo, 2026-01-05 es lunes: semanas consecutivas.
        val records = listOf(
            record(weightKg = 1.0, recordedAt = limaMillis(2026, 1, 4, hour = 23, minute = 30)),
            record(weightKg = 3.0, recordedAt = limaMillis(2026, 1, 5, hour = 0, minute = 30))
        )
        // "Ahora" en la semana siguiente a la segunda, para que la ventana sean justo esas
        // dos semanas (lunes 2026-01-05 es el lunes de la semana siguiente a la del domingo).
        val now = limaMillis(2026, 1, 12)

        val pace = calculateRecyclingPaceKg(records, now)

        // Si cayeran en la misma semana habría una sola semana con registros (kg=4) y, al
        // faltar la segunda semana con registros, el resultado sería null.
        assertEquals(1.8, pace!!, 0.001) // ema0 = 1.0; ema1 = 0,4*3 + 0,6*1 = 1,8
    }

    @Test
    fun `con alfa 0,4 el ritmo da el valor esperado`() {
        // 2026-01-05 es lunes. Tres semanas completas: 2, 4 y 6 kg; "ahora" es la semana 4.
        val records = listOf(
            record(weightKg = 2.0, recordedAt = limaMillis(2026, 1, 5)),
            record(weightKg = 4.0, recordedAt = limaMillis(2026, 1, 12)),
            record(weightKg = 6.0, recordedAt = limaMillis(2026, 1, 19))
        )
        val now = limaMillis(2026, 1, 26)

        val pace = calculateRecyclingPaceKg(records, now)

        // ema0 = 2; ema1 = 0,4*4 + 0,6*2 = 2,8; ema2 = 0,4*6 + 0,6*2,8 = 4,08
        assertEquals(4.08, pace!!, 0.001)
    }

    @Test
    fun `con menos de 2 semanas con registros no hay ritmo`() {
        // Una sola semana completa con historial.
        val records = listOf(record(weightKg = 5.0, recordedAt = limaMillis(2026, 1, 5)))
        val now = limaMillis(2026, 1, 12)

        assertNull(calculateRecyclingPaceKg(records, now))
    }

    @Test
    fun `una semana completa sin registros entre dos con registros no cuenta como ritmo suficiente`() {
        // Semana 1 con registros, semana 2 sin registros, semana 3 (la actual) no cuenta.
        val records = listOf(record(weightKg = 5.0, recordedAt = limaMillis(2026, 1, 5)))
        val now = limaMillis(2026, 1, 19) // dos semanas después: semana del 12 queda sin registros

        assertNull(calculateRecyclingPaceKg(records, now))
    }

    @Test
    fun `las semanas anteriores al primer registro no cuentan`() {
        // Primer registro en la semana del 2026-01-05; sin el recorte, la ventana de 8 semanas
        // completas arrastraría 6 semanas vacías anteriores y el EMA saldría muy distinto.
        val records = listOf(
            record(weightKg = 10.0, recordedAt = limaMillis(2026, 1, 5)),
            record(weightKg = 5.0, recordedAt = limaMillis(2026, 1, 12))
        )
        val now = limaMillis(2026, 1, 19)

        val pace = calculateRecyclingPaceKg(records, now)

        // ema0 = 10; ema1 = 0,4*5 + 0,6*10 = 8
        assertEquals(8.0, pace!!, 0.001)
    }

    @Test
    fun `sin registros no hay ritmo`() {
        assertNull(calculateRecyclingPaceKg(emptyList(), limaMillis(2026, 1, 19)))
    }
}
