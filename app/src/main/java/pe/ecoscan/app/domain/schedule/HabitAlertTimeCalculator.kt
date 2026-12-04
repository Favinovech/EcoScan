package pe.ecoscan.app.domain.schedule

import java.time.Instant
import java.time.ZoneId

// Milisegundos desde "nowMillis" hasta la próxima vez que sean "hour:minute" en la zona
// indicada (HU13 criterio 5: el Worker de alertas de hábitos corre una vez al día, la primera
// vez a las 19:00 de America/Lima). Función pura (solo java.time), igual que
// calculateInitialDelayMillis en ReminderTimeCalculator.kt, pero sin depender de un día de la
// semana: se repite todos los días.
fun calculateInitialDelayUntilDailyTimeMillis(
    hour: Int,
    minute: Int = 0,
    nowMillis: Long,
    zone: ZoneId = ZoneId.of("America/Lima")
): Long {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    var next = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)

    if (!next.isAfter(now)) {
        next = next.plusDays(1)
    }

    return next.toInstant().toEpochMilli() - nowMillis
}
