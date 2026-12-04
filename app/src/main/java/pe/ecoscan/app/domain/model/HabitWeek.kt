package pe.ecoscan.app.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

// Lunes de la semana (lunes a domingo) que contiene ese instante, en la zona dada. Lo
// comparten RecyclingPaceCalculator y WeeklyGoalCalculator para que ambos agrupen los
// registros en las mismas semanas.
internal fun mondayOf(epochMillis: Long, zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(epochMillis)
        .atZone(zone)
        .toLocalDate()
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

internal fun LocalDate.startOfDayMillis(zone: ZoneId): Long = atStartOfDay(zone).toInstant().toEpochMilli()
