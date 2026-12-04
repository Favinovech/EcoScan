package pe.ecoscan.app.domain.model

import java.time.ZoneId

// Ritmo de reciclaje del usuario (HU13, criterio 2): promedio móvil exponencial (EMA, α = 0,4)
// de los kg reciclados por semana (lunes a domingo), de la semana más antigua a la más
// reciente. Toma hasta las últimas PACE_MAX_WEEKS semanas completas (la semana en curso no
// cuenta), sin pasar antes de la semana del primer registro del usuario. Función pura (solo
// java.time) para poder probarla con JUnit sin depender de Android.
fun calculateRecyclingPaceKg(
    records: List<WasteRecord>,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.of("America/Lima")
): Double? {
    if (records.isEmpty()) return null

    val currentMonday = mondayOf(nowMillis, zone)
    val firstMonday = mondayOf(records.minOf { it.recordedAt }, zone)
    val oldestAllowedMonday = currentMonday.minusWeeks(HabitInsightsConstants.PACE_MAX_WEEKS.toLong())
    val windowStartMonday = maxOf(firstMonday, oldestAllowedMonday)

    val weekMondays = generateSequence(windowStartMonday) { it.plusWeeks(1) }
        .takeWhile { it < currentMonday }
        .toList()
    if (weekMondays.size < 2) return null

    val kgByMonday = weekMondays.associateWith { 0.0 }.toMutableMap()
    records.forEach { record ->
        val monday = mondayOf(record.recordedAt, zone)
        if (kgByMonday.containsKey(monday)) {
            kgByMonday[monday] = kgByMonday.getValue(monday) + record.weightKg
        }
    }

    val weeklyKg = weekMondays.map { kgByMonday.getValue(it) }
    val weeksWithRecords = weeklyKg.count { it > 0.0 }
    if (weeksWithRecords < HabitInsightsConstants.PACE_MIN_WEEKS_WITH_RECORDS) return null

    return weeklyKg.reduce { ema, kg ->
        HabitInsightsConstants.PACE_EMA_ALPHA * kg + (1 - HabitInsightsConstants.PACE_EMA_ALPHA) * ema
    }
}
