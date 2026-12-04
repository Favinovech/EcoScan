package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class HabitAlertDetectorTest {

    private val lima = ZoneId.of("America/Lima")

    // "now" es un domingo: así la ventana de "últimos 7 días" (hoy y los 6 días anteriores)
    // coincide exactamente con el lunes a sábado de la semana actual, sin tocar las semanas
    // base (las 4 semanas completas anteriores a la actual).
    private val now = LocalDate.of(2026, 3, 22)
    private val currentWeekStart = now.minusDays(6)
    private val nowMillis = millisAt(now)

    private fun millisAt(date: LocalDate, time: LocalTime = LocalTime.of(8, 0)) =
        date.atTime(time).atZone(lima).toInstant().toEpochMilli()

    private fun record(date: LocalDate, id: String = date.toString()) =
        WasteRecord(id = id, category = WasteCategory.PLASTIC, weightKg = 1.0, points = 10, recordedAt = millisAt(date))

    // 4 registros distintos por semana en cada una de las 4 semanas completas anteriores a la
    // actual: base = 4.0 días/semana.
    private fun baseWeeksRecords(): List<WasteRecord> =
        (1..4).flatMap { weekOffset ->
            val weekStart = currentWeekStart.minusDays(7L * weekOffset)
            listOf(0, 1, 2, 3).map { dayOffset -> record(weekStart.plusDays(dayOffset.toLong())) }
        }

    @Test
    fun `con menos de 2 semanas completas no hay alerta`() {
        val oneWeekAgo = currentWeekStart.minusDays(7)
        val records = listOf(
            record(oneWeekAgo),
            record(oneWeekAgo.plusDays(2)),
            record(oneWeekAgo.plusDays(4))
        )

        assertNull(detectHabitAlert(records, nowMillis, lima))
    }

    @Test
    fun `con registros hoy no hay alerta`() {
        val records = baseWeeksRecords() + record(now)

        assertNull(detectHabitAlert(records, nowMillis, lima))
    }

    @Test
    fun `la caida se activa justo a la mitad de la base`() {
        // Últimos 7 días (lunes a sábado de la semana actual): 2 días con registro (viernes y
        // sábado). base = 4.0, mitad = 2.0; 2 <= 2.0 activa la caída.
        val records = baseWeeksRecords() +
            record(currentWeekStart.plusDays(4)) +
            record(currentWeekStart.plusDays(5))

        val alert = detectHabitAlert(records, nowMillis, lima)

        assertTrue(alert is HabitAlert.FrequencyDrop)
        val drop = alert as HabitAlert.FrequencyDrop
        assertEquals(2, drop.daysWithRecordsLast7)
        assertEquals(4.0, drop.baseDaysPerWeek, 0.0001)
    }

    @Test
    fun `la caida no se activa con un dia mas que la mitad de la base`() {
        // 3 días con registro en los últimos 7 días: 3 > 2.0 (mitad de la base), no activa.
        val records = baseWeeksRecords() +
            record(currentWeekStart.plusDays(3)) +
            record(currentWeekStart.plusDays(4)) +
            record(currentWeekStart.plusDays(5))

        assertNull(detectHabitAlert(records, nowMillis, lima))
    }

    @Test
    fun `la inactividad se activa a los 5 dias sin registros`() {
        // base = 1.0 (1 día por semana en las 4 semanas base, con "off" el lunes de cada
        // semana para no afectar la caída); último registro el martes de la semana actual,
        // 5 días antes de hoy (domingo).
        val baseWeeks = (1..4).map { weekOffset -> record(currentWeekStart.minusDays(7L * weekOffset)) }
        val records = baseWeeks + record(currentWeekStart.plusDays(1))

        val alert = detectHabitAlert(records, nowMillis, lima)

        assertTrue(alert is HabitAlert.Inactivity)
        assertEquals(5, (alert as HabitAlert.Inactivity).daysWithoutRecords)
    }

    @Test
    fun `la inactividad no se activa a los 4 dias sin registros`() {
        val baseWeeks = (1..4).map { weekOffset -> record(currentWeekStart.minusDays(7L * weekOffset)) }
        val records = baseWeeks + record(currentWeekStart.plusDays(2))

        assertNull(detectHabitAlert(records, nowMillis, lima))
    }

    @Test
    fun `si se cumplen caida e inactividad a la vez gana la inactividad`() {
        // base = 4.0 (como baseWeeksRecords), pero sin ningún registro en la semana actual: el
        // último registro es el domingo de la última semana base, 7 días antes de hoy. Eso
        // cumple la inactividad (>=5 días) y también la caída (0 días en los últimos 7).
        val lastBaseWeekStart = currentWeekStart.minusDays(7)
        val records = baseWeeksRecords() + record(lastBaseWeekStart.plusDays(6))

        val alert = detectHabitAlert(records, nowMillis, lima)

        assertTrue(alert is HabitAlert.Inactivity)
        assertEquals(7, (alert as HabitAlert.Inactivity).daysWithoutRecords)
    }
}
