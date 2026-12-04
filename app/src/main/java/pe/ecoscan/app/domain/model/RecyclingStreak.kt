package pe.ecoscan.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Racha de reciclaje (insignia "Semana verde", HU10 parte 2): la cantidad más larga de días
// consecutivos, en algún momento del historial, con al menos un registro. Varios registros el
// mismo día cuentan una vez; un día sin registros reinicia la racha. Función pura (solo
// java.time) para poder probarla con JUnit sin depender de Android.
fun longestRecyclingStreakDays(
    recordedAtMillis: List<Long>,
    zone: ZoneId = ZoneId.of("America/Lima")
): Int {
    val distinctDays = recordedAtMillis.toDistinctSortedDays(zone)
    if (distinctDays.isEmpty()) return 0

    var longest = 1
    var current = 1
    for (i in 1 until distinctDays.size) {
        current = if (distinctDays[i - 1].plusDays(1) == distinctDays[i]) current + 1 else 1
        longest = maxOf(longest, current)
    }
    return longest
}

// Racha actual (HU13, motor de recomendaciones): días consecutivos con al menos un
// registro que terminan hoy o ayer, en la zona dada. Si el último registro es de antes de
// ayer, la racha ya se cortó y devuelve 0. No modifica longestRecyclingStreakDays: ambas
// funciones comparten solo la extracción de días distintos.
fun currentRecyclingStreakDays(
    recordedAtMillis: List<Long>,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.of("America/Lima")
): Int {
    val distinctDays = recordedAtMillis.toDistinctSortedDays(zone)
    if (distinctDays.isEmpty()) return 0

    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val lastDay = distinctDays.last()
    if (lastDay != today && lastDay != today.minusDays(1)) return 0

    var streak = 1
    for (i in distinctDays.size - 1 downTo 1) {
        if (distinctDays[i - 1].plusDays(1) == distinctDays[i]) streak++ else break
    }
    return streak
}

private fun List<Long>.toDistinctSortedDays(zone: ZoneId): List<LocalDate> =
    map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        .distinct()
        .sorted()
