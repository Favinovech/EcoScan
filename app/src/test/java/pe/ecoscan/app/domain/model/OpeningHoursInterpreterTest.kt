package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId

private val LIMA = ZoneId.of("America/Lima")

// 2026-01-05 es lunes.
private fun limaAt(day: Int, hour: Int, minute: Int = 0) =
    java.time.ZonedDateTime.of(2026, 1, day, hour, minute, 0, 0, LIMA)

private const val MONDAY = 5
private const val WEDNESDAY = 7
private const val FRIDAY = 9
private const val SATURDAY = 10
private const val SUNDAY = 11
private const val NEXT_MONDAY = 12

class OpeningHoursInterpreterTest {

    @Test
    fun `24 7 esta siempre abierto sin hora de cierre`() {
        val status = interpretOpeningHours("24/7", limaAt(WEDNESDAY, 3))
        assertEquals(OpeningHoursStatus.OpenNow(closesAt = null), status)
    }

    @Test
    fun `un miercoles a las 10 esta abierto y cierra a las 17`() {
        val status = interpretOpeningHours("Mo-Fr 08:00-17:00", limaAt(WEDNESDAY, 10))
        assertEquals(OpeningHoursStatus.OpenNow(LocalTime.of(17, 0)), status)
    }

    @Test
    fun `un miercoles a las 07 abre hoy a las 08`() {
        val status = interpretOpeningHours("Mo-Fr 08:00-17:00", limaAt(WEDNESDAY, 7))
        assertEquals(OpeningHoursStatus.OpensLaterToday(LocalTime.of(8, 0)), status)
    }

    @Test
    fun `un miercoles a las 18 esta cerrado y abre mañana a las 08`() {
        val status = interpretOpeningHours("Mo-Fr 08:00-17:00", limaAt(WEDNESDAY, 18))
        assertEquals(OpeningHoursStatus.ClosedToday(LocalTime.of(8, 0), DayOfWeek.THURSDAY), status)
    }

    @Test
    fun `un sabado con esa regla abre el lunes`() {
        val status = interpretOpeningHours("Mo-Fr 08:00-17:00", limaAt(SATURDAY, 10))
        assertEquals(OpeningHoursStatus.ClosedToday(LocalTime.of(8, 0), DayOfWeek.MONDAY), status)
    }

    @Test
    fun `varios rangos en un dia- entre rangos abre mas tarde hoy`() {
        val status = interpretOpeningHours("Mo-Fr 08:00-12:00,14:00-18:00", limaAt(WEDNESDAY, 13))
        assertEquals(OpeningHoursStatus.OpensLaterToday(LocalTime.of(14, 0)), status)
    }

    @Test
    fun `varios rangos en un dia- dentro del primer rango esta abierto`() {
        val status = interpretOpeningHours("Mo-Fr 08:00-12:00,14:00-18:00", limaAt(WEDNESDAY, 9))
        assertEquals(OpeningHoursStatus.OpenNow(LocalTime.of(12, 0)), status)
    }

    @Test
    fun `un espacio despues de la coma entre rangos se interpreta igual que sin el espacio`() {
        val sinEspacio = "Mo-Fr 08:00-12:00,14:00-18:00"
        val conEspacio = "Mo-Fr 08:00-12:00, 14:00-18:00"

        assertEquals(
            interpretOpeningHours(sinEspacio, limaAt(WEDNESDAY, 13)),
            interpretOpeningHours(conEspacio, limaAt(WEDNESDAY, 13))
        )
        assertEquals(
            OpeningHoursStatus.OpensLaterToday(LocalTime.of(14, 0)),
            interpretOpeningHours(conEspacio, limaAt(WEDNESDAY, 13))
        )
    }

    @Test
    fun `off cierra ese dia y busca el siguiente con horario`() {
        val status = interpretOpeningHours("Mo-Su 08:00-18:00; We off", limaAt(WEDNESDAY, 10))
        assertEquals(OpeningHoursStatus.ClosedToday(LocalTime.of(8, 0), DayOfWeek.THURSDAY), status)
    }

    @Test
    fun `una regla posterior reemplaza a la anterior para ese dia`() {
        val raw = "Mo-Fr 08:00-17:00; Fr 09:00-13:00"
        // El viernes ya no usa 08:00-17:00: a las 10:00 cierra a las 13:00, no a las 17:00.
        assertEquals(
            OpeningHoursStatus.OpenNow(LocalTime.of(13, 0)),
            interpretOpeningHours(raw, limaAt(FRIDAY, 10))
        )
        // A las 14:00 ya cerró (la regla de 08-17 ya no aplica el viernes); abre el lunes.
        assertEquals(
            OpeningHoursStatus.ClosedToday(LocalTime.of(8, 0), DayOfWeek.MONDAY),
            interpretOpeningHours(raw, limaAt(FRIDAY, 14))
        )
    }

    @Test
    fun `rango de dias que da la vuelta cubre de viernes a lunes`() {
        val raw = "Fr-Mo 09:00-13:00"
        assertEquals(OpeningHoursStatus.OpenNow(LocalTime.of(13, 0)), interpretOpeningHours(raw, limaAt(SATURDAY, 10)))
        assertEquals(OpeningHoursStatus.OpenNow(LocalTime.of(13, 0)), interpretOpeningHours(raw, limaAt(SUNDAY, 10)))
        assertEquals(OpeningHoursStatus.OpenNow(LocalTime.of(13, 0)), interpretOpeningHours(raw, limaAt(NEXT_MONDAY, 10)))
        // El martes no está en el rango: busca el próximo día con horario (viernes).
        assertEquals(
            OpeningHoursStatus.ClosedToday(LocalTime.of(9, 0), DayOfWeek.FRIDAY),
            interpretOpeningHours(raw, limaAt(13, 10))
        )
    }

    @Test
    fun `lista de dias sueltos con coma`() {
        val status = interpretOpeningHours("Mo,We,Fr 08:00-12:00", limaAt(WEDNESDAY, 9))
        assertEquals(OpeningHoursStatus.OpenNow(LocalTime.of(12, 0)), status)
    }

    @Test
    fun `formatos no soportados dan desconocido`() {
        val unsupported = listOf(
            "Mo-Fr 08:00-17:00; PH off",
            "Jan-Dec Mo-Fr 08:00-17:00",
            "08:00-18:00+",
            "22:00-02:00",
            "sunrise-sunset",
            "Mo-Fr 08:00-17:00 \"excepto feriados\""
        )
        unsupported.forEach { raw ->
            assertEquals("fallo con '$raw'", OpeningHoursStatus.Unknown, interpretOpeningHours(raw, limaAt(WEDNESDAY, 10)))
        }
    }

    @Test
    fun `texto vacio o nulo da desconocido`() {
        assertEquals(OpeningHoursStatus.Unknown, interpretOpeningHours("", limaAt(WEDNESDAY, 10)))
        assertEquals(OpeningHoursStatus.Unknown, interpretOpeningHours("   ", limaAt(WEDNESDAY, 10)))
        assertEquals(OpeningHoursStatus.Unknown, interpretOpeningHours(null, limaAt(WEDNESDAY, 10)))
    }
}
