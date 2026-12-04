package pe.ecoscan.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

private const val GOAL_URGENT_DAYS_LEFT = 3
private const val DAYS_PER_WEEK = 7
private const val STREAK_AT_RISK_MIN_DAYS = 2
private const val BADGE_CLOSE_MIN_PROGRESS = 0.5f
private const val LEVEL_CLOSE_MAX_REMAINING = 0.20f
private const val TRY_OTHER_CATEGORY_MIN_RECORDS = 5
private const val CATEGORY_WINDOW_DAYS = 90L

// Motor de recomendaciones (HU13 criterio 1): función pura que combina lo que ya calcularon
// GetHabitInsightsUseCase, GetEcoPointsProgressUseCase, currentRecyclingStreakDays y
// GetRecommendedCollectionPointUseCase, y devuelve hasta 5 acciones ordenadas por prioridad
// (mayor primero; en empate, el orden de RecommendedActionType). Ningún tipo se repite.
// Sin historial (insights == null) devuelve una sola acción: "Escanea tu primer residuo".
fun calculateRecommendedActions(
    insights: HabitInsights?,
    ecoPointsProgress: EcoPointsProgress,
    currentStreakDays: Int,
    records: List<WasteRecord>,
    collectionPointResult: CollectionPointRecommendationResult?,
    now: ZonedDateTime = ZonedDateTime.now(ZoneId.of("America/Lima"))
): List<RecommendedAction> {
    if (insights == null) return listOf(RecommendedAction.FirstScan)

    val actions = listOfNotNull(
        goalBehindAction(insights.weeklyGoal, now),
        streakAtRiskAction(currentStreakDays, records, now),
        visitCollectionPointAction(collectionPointResult),
        badgeCloseAction(ecoPointsProgress.badges),
        levelCloseAction(ecoPointsProgress.levelProgress),
        reduceMaterialAction(insights.materialPrediction),
        tryOtherCategoryAction(records, now),
        goalReachedAction(insights.weeklyGoal)
    )

    return actions
        .sortedWith(compareByDescending<RecommendedAction> { it.priority }.thenBy { it.type.ordinal })
        .take(RecommendedAction.MAX_ACTIONS)
}

// 90 (o 60 con más de 3 días): falta para la meta de la semana y cuántos días quedan,
// contando hoy, hasta el domingo.
private fun goalBehindAction(goal: WeeklyGoalInsight, now: ZonedDateTime): RecommendedAction.GoalBehind? {
    val missingKg = goal.goalKg - goal.currentWeekKg
    if (missingKg <= 0.0) return null
    val daysLeft = DAYS_PER_WEEK - now.dayOfWeek.value + 1
    return RecommendedAction.GoalBehind(
        missingKg = missingKg,
        daysLeft = daysLeft,
        isUrgent = daysLeft <= GOAL_URGENT_DAYS_LEFT
    )
}

// 85: racha viva de 2 días o más que todavía no tiene registro hoy (si ya hay uno hoy, la
// racha ya sigue viva y no hay riesgo).
private fun streakAtRiskAction(
    currentStreakDays: Int,
    records: List<WasteRecord>,
    now: ZonedDateTime
): RecommendedAction.StreakAtRisk? {
    if (currentStreakDays < STREAK_AT_RISK_MIN_DAYS) return null
    val today = now.toLocalDate()
    val hasRecordToday = records.any { it.recordedAt.toLocalDate(now.zone) == today }
    if (hasRecordToday) return null
    return RecommendedAction.StreakAtRisk(currentStreakDays)
}

// 75: el punto recomendado de la parte 2 está abierto ahora y recibe el material previsto.
private fun visitCollectionPointAction(
    result: CollectionPointRecommendationResult?
): RecommendedAction.VisitCollectionPoint? {
    if (result !is CollectionPointRecommendationResult.Recommended) return null
    val material = result.predictedMaterial ?: return null
    val best = result.ranking.best
    if (best.openingStatus !is OpeningHoursStatus.OpenNow) return null
    if (!best.collectionPoint.acceptedMaterials.contains(material)) return null
    return RecommendedAction.VisitCollectionPoint(best.collectionPoint, material)
}

// 70: la insignia sin desbloquear más cercana a completarse, con progreso >= 50%.
private fun badgeCloseAction(badges: List<Badge>): RecommendedAction.BadgeClose? {
    val closest = badges
        .filter { !it.unlocked && it.goal > 0 && it.progress.toFloat() / it.goal >= BADGE_CLOSE_MIN_PROGRESS }
        .maxByOrNull { it.progress.toFloat() / it.goal }
        ?: return null
    return RecommendedAction.BadgeClose(closest)
}

// 65: falta 20% o menos del tramo del nivel actual para subir de nivel.
private fun levelCloseAction(levelProgress: EcoPointsLevelProgress): RecommendedAction.LevelClose? {
    if (levelProgress.nextLevel == null) return null
    val remaining = 1f - levelProgress.progress
    if (remaining > LEVEL_CLOSE_MAX_REMAINING) return null
    return RecommendedAction.LevelClose(levelProgress)
}

// 50: hay material previsto; la presentación arma el texto con su primer consejo.
private fun reduceMaterialAction(prediction: MaterialPrediction): RecommendedAction.ReduceMaterial? {
    val category = prediction.category ?: return null
    return RecommendedAction.ReduceMaterial(category)
}

// 40: con 5 registros o más, alguna categoría sin registros en los últimos 90 días; se
// sugiere la que da más EcoPuntos por kg.
private fun tryOtherCategoryAction(
    records: List<WasteRecord>,
    now: ZonedDateTime
): RecommendedAction.TryOtherCategory? {
    if (records.size < TRY_OTHER_CATEGORY_MIN_RECORDS) return null
    val windowStartMillis = now.minusDays(CATEGORY_WINDOW_DAYS).toInstant().toEpochMilli()
    val recentCategories = records
        .filter { it.recordedAt >= windowStartMillis }
        .map { it.category }
        .toSet()
    val candidate = WasteCategory.entries
        .filter { it !in recentCategories }
        .maxByOrNull { WasteDisposalInfo.getDefaultPoints(it) }
        ?: return null
    return RecommendedAction.TryOtherCategory(candidate, WasteDisposalInfo.getDefaultPoints(candidate))
}

// 30: ya alcanzó la meta de la semana; si su ritmo ya llega a la meta del perfil, sugiere
// subirla.
private fun goalReachedAction(goal: WeeklyGoalInsight): RecommendedAction.GoalReached? {
    if (goal.currentWeekKg < goal.goalKg) return null
    return RecommendedAction.GoalReached(goal.profileGoalKg, goal.reachesProfileGoal)
}

private fun Long.toLocalDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
