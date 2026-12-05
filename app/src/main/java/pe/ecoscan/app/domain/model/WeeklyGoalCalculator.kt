package pe.ecoscan.app.domain.model

import java.time.ZoneId
import kotlin.math.ceil

// Meta ajustada de la semana en curso (HU13, criterio 2).
// goalKg: meta de esta semana, ya ajustada al ritmo y redondeada hacia arriba a 0,5 kg.
// profileGoalKg: meta de largo plazo que el usuario eligió en su perfil.
// currentWeekKg: lo reciclado desde el lunes 00:00 (America/Lima) de la semana en curso.
// progress: currentWeekKg / goalKg.
// paceKg: ritmo del usuario (criterio 2); null si todavía no hay suficiente historial.
// reachesProfileGoal: true si el ritmo ya alcanza o supera la meta del perfil.
data class WeeklyGoalInsight(
    val goalKg: Double,
    val profileGoalKg: Int,
    val currentWeekKg: Double,
    val progress: Float,
    val paceKg: Double?,
    val reachesProfileGoal: Boolean
)

// Función pura: combina el ritmo (ya calculado con calculateRecyclingPaceKg) con la meta del
// perfil para decidir la meta de esta semana, según las reglas de la HU13.
fun calculateWeeklyGoal(
    records: List<WasteRecord>,
    profileGoalKg: Int,
    paceKg: Double?,
    nowMillis: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.of("America/Lima")
): WeeklyGoalInsight {
    val profileGoal = profileGoalKg.toDouble()
    val rawGoalKg = when {
        paceKg == null -> minOf(profileGoal, HabitInsightsConstants.GOAL_NO_PACE_FALLBACK_KG)
        paceKg >= profileGoal -> profileGoal
        else -> minOf(
            profileGoal,
            maxOf(
                paceKg * HabitInsightsConstants.GOAL_INCREASE_FACTOR,
                paceKg + HabitInsightsConstants.GOAL_MIN_INCREASE_KG
            )
        )
    }
    val goalKg = roundUpToStep(rawGoalKg, HabitInsightsConstants.GOAL_ROUNDING_STEP_KG)

    val currentWeekStartMillis = mondayOf(nowMillis, zone).startOfDayMillis(zone)
    val currentWeekKg = records
        .filter { it.recordedAt >= currentWeekStartMillis }
        .sumOf { it.weightKg }

    return WeeklyGoalInsight(
        goalKg = goalKg,
        profileGoalKg = profileGoalKg,
        currentWeekKg = currentWeekKg,
        progress = if (goalKg > 0) (currentWeekKg / goalKg).toFloat() else 0f,
        paceKg = paceKg,
        reachesProfileGoal = paceKg != null && paceKg >= profileGoal
    )
}

private fun roundUpToStep(value: Double, step: Double): Double = ceil(value / step) * step
