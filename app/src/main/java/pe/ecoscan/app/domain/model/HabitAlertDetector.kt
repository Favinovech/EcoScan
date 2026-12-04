package pe.ecoscan.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Detección de caída de frecuencia e inactividad (HU13 criterio 5): función pura que solo mira
// los días (no la cantidad de registros) con al menos un registro. Reutiliza mondayOf de
// HabitWeek.kt para agrupar en las mismas semanas (lunes a domingo) que WeeklyGoalCalculator.
//
// La base es el promedio de días con registro por semana en hasta las últimas 4 semanas
// completas anteriores a la actual, sin contar antes de la semana del primer registro; hacen
// falta al menos 2 semanas completas para tener una base confiable. Si hay registros hoy no hay
// alerta. Si se cumplen caída e inactividad a la vez, gana la inactividad.
fun detectHabitAlert(
    records: List<WasteRecord>,
    nowMillis: Long,
    zone: ZoneId = ZoneId.of("America/Lima")
): HabitAlert? {
    if (records.isEmpty()) return null

    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val recordDays = records.map { Instant.ofEpochMilli(it.recordedAt).atZone(zone).toLocalDate() }
        .distinct()
        .sorted()
    if (recordDays.last() == today) return null

    val currentWeekStart = mondayOf(nowMillis, zone)
    val firstRecordWeekStart = mondayOf(records.minOf { it.recordedAt }, zone)
    val availableWeeks = (currentWeekStart.toEpochDay() - firstRecordWeekStart.toEpochDay()) / 7
    if (availableWeeks < HabitAlertConstants.MIN_COMPLETE_WEEKS) return null

    val weeksToAverage = minOf(availableWeeks, HabitAlertConstants.MAX_BASE_WEEKS.toLong())
    val baseDaysPerWeek = (1..weeksToAverage).map { weekOffset ->
        val weekStart = currentWeekStart.minusWeeks(weekOffset)
        val weekEnd = weekStart.plusWeeks(1)
        recordDays.count { it >= weekStart && it < weekEnd }
    }.average()

    val last7Start = today.minusDays(HabitAlertConstants.RECENT_WINDOW_DAYS - 1)
    val daysWithRecordsLast7 = recordDays.count { it >= last7Start && it <= today }
    val daysWithoutRecords = (today.toEpochDay() - recordDays.last().toEpochDay()).toInt()

    val isInactivity = baseDaysPerWeek >= HabitAlertConstants.INACTIVITY_MIN_BASE_DAYS_PER_WEEK &&
        daysWithoutRecords >= HabitAlertConstants.INACTIVITY_MIN_DAYS_WITHOUT_RECORDS
    val isDrop = baseDaysPerWeek >= HabitAlertConstants.DROP_MIN_BASE_DAYS_PER_WEEK &&
        daysWithRecordsLast7 <= baseDaysPerWeek / 2.0

    return when {
        isInactivity -> HabitAlert.Inactivity(daysWithoutRecords)
        isDrop -> HabitAlert.FrequencyDrop(daysWithRecordsLast7, baseDaysPerWeek)
        else -> null
    }
}
