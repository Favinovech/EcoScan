package pe.ecoscan.app.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

// Estado del horario de un punto de acopio en un instante dado, en America/Lima (HU13
// criterio 4). OpenNow.closesAt es null solo cuando el horario es "24/7" (nunca cierra).
sealed class OpeningHoursStatus {
    data class OpenNow(val closesAt: LocalTime?) : OpeningHoursStatus()
    data class OpensLaterToday(val opensAt: LocalTime) : OpeningHoursStatus()
    data class ClosedToday(val opensAt: LocalTime, val opensOn: DayOfWeek) : OpeningHoursStatus()
    data object Unknown : OpeningHoursStatus()
}
