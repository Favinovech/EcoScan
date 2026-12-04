package pe.ecoscan.app.domain.model

import java.time.Instant
import java.time.ZoneId

// Racha de reciclaje (insignia "Semana verde", HU10 parte 2): la cantidad más larga de días
// consecutivos, en algún momento del historial, con al menos un registro. Varios registros el
// mismo día cuentan una vez; un día sin registros reinicia la racha. Función pura (solo
// java.time) para poder probarla con JUnit sin depender de Android.
fun longestRecyclingStreakDays(
    recordedAtMillis: List<Long>,
    zone: ZoneId = ZoneId.of("America/Lima")
): Int {
    val distinctDays = recordedAtMillis
        .map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        .distinct()
        .sorted()
    if (distinctDays.isEmpty()) return 0

    var longest = 1
    var current = 1
    for (i in 1 until distinctDays.size) {
        current = if (distinctDays[i - 1].plusDays(1) == distinctDays[i]) current + 1 else 1
        longest = maxOf(longest, current)
    }
    return longest
}
