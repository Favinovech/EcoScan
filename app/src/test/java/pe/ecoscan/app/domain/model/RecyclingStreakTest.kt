package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

private val LIMA = ZoneId.of("America/Lima")

private fun limaMillis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long =
    ZonedDateTime.of(year, month, day, hour, minute, 0, 0, LIMA).toInstant().toEpochMilli()

class RecyclingStreakTest {

    @Test
    fun `sin registros la racha es cero`() {
        assertEquals(0, longestRecyclingStreakDays(emptyList()))
    }

    @Test
    fun `7 dias seguidos desbloquean la racha`() {
        val millis = (1..7).map { day -> limaMillis(2026, 1, day) }
        assertEquals(7, longestRecyclingStreakDays(millis))
    }

    @Test
    fun `un dia saltado reinicia la racha`() {
        val millis = listOf(
            limaMillis(2026, 1, 1),
            limaMillis(2026, 1, 2),
            limaMillis(2026, 1, 3),
            // Se salta el 4.
            limaMillis(2026, 1, 5),
            limaMillis(2026, 1, 6)
        )
        assertEquals(3, longestRecyclingStreakDays(millis))
    }

    @Test
    fun `varios registros el mismo dia cuentan una vez`() {
        val millis = listOf(
            limaMillis(2026, 1, 1, hour = 8),
            limaMillis(2026, 1, 1, hour = 20),
            limaMillis(2026, 1, 2, hour = 9)
        )
        assertEquals(2, longestRecyclingStreakDays(millis))
    }

    @Test
    fun `23h30 y 00h30 del dia siguiente en Lima cuentan como dias distintos`() {
        val millis = listOf(
            limaMillis(2026, 1, 1, hour = 23, minute = 30),
            limaMillis(2026, 1, 2, hour = 0, minute = 30)
        )
        assertEquals(2, longestRecyclingStreakDays(millis))
    }

    @Test
    fun `racha actual sin registros es cero`() {
        val now = limaMillis(2026, 1, 10)
        assertEquals(0, currentRecyclingStreakDays(emptyList(), now))
    }

    @Test
    fun `racha actual que termina hoy cuenta hasta hoy`() {
        val now = limaMillis(2026, 1, 10)
        val millis = listOf(limaMillis(2026, 1, 8), limaMillis(2026, 1, 9), limaMillis(2026, 1, 10))
        assertEquals(3, currentRecyclingStreakDays(millis, now))
    }

    @Test
    fun `racha actual que termina ayer sigue viva`() {
        val now = limaMillis(2026, 1, 10)
        val millis = listOf(limaMillis(2026, 1, 8), limaMillis(2026, 1, 9))
        assertEquals(2, currentRecyclingStreakDays(millis, now))
    }

    @Test
    fun `racha actual se corta si el ultimo registro es de antes de ayer`() {
        val now = limaMillis(2026, 1, 10)
        val millis = listOf(limaMillis(2026, 1, 7), limaMillis(2026, 1, 8))
        assertEquals(0, currentRecyclingStreakDays(millis, now))
    }

    @Test
    fun `racha actual con 23h30 y 00h30 en Lima cuenta dias distintos`() {
        val now = limaMillis(2026, 1, 2, hour = 1)
        val millis = listOf(
            limaMillis(2026, 1, 1, hour = 23, minute = 30),
            limaMillis(2026, 1, 2, hour = 0, minute = 30)
        )
        assertEquals(2, currentRecyclingStreakDays(millis, now))
    }
}
