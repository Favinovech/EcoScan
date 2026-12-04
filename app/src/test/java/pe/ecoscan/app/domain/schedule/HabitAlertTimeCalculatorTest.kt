package pe.ecoscan.app.domain.schedule

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class HabitAlertTimeCalculatorTest {

    private val lima = ZoneId.of("America/Lima")

    private fun millisAt(date: LocalDate, time: LocalTime) =
        date.atTime(time).atZone(lima).toInstant().toEpochMilli()

    @Test
    fun `si todavia no son las 19 00, la proxima ocurrencia es hoy a las 19 00`() {
        val now = LocalDate.of(2026, 10, 19)
        val nowMillis = millisAt(now, LocalTime.of(10, 0))

        val delay = calculateInitialDelayUntilDailyTimeMillis(hour = 19, nowMillis = nowMillis, zone = lima)

        assertEquals(millisAt(now, LocalTime.of(19, 0)) - nowMillis, delay)
    }

    @Test
    fun `si ya pasaron las 19 00, la proxima ocurrencia es mañana a las 19 00`() {
        val now = LocalDate.of(2026, 10, 19)
        val nowMillis = millisAt(now, LocalTime.of(20, 0))

        val delay = calculateInitialDelayUntilDailyTimeMillis(hour = 19, nowMillis = nowMillis, zone = lima)

        assertEquals(millisAt(now.plusDays(1), LocalTime.of(19, 0)) - nowMillis, delay)
    }

    @Test
    fun `si la hora es exactamente ahora, la proxima ocurrencia es mañana`() {
        val now = LocalDate.of(2026, 10, 19)
        val nowMillis = millisAt(now, LocalTime.of(19, 0))

        val delay = calculateInitialDelayUntilDailyTimeMillis(hour = 19, nowMillis = nowMillis, zone = lima)

        assertEquals(millisAt(now.plusDays(1), LocalTime.of(19, 0)) - nowMillis, delay)
    }
}
