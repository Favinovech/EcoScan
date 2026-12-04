package pe.ecoscan.app.domain.model

// Tipo de cada acción recomendada (HU13, motor de recomendaciones). Sirve para no repetir
// el mismo tipo dos veces en la lista y para que la presentación elija ícono y texto.
enum class RecommendedActionType {
    GOAL_BEHIND,
    STREAK_AT_RISK,
    VISIT_COLLECTION_POINT,
    BADGE_CLOSE,
    LEVEL_CLOSE,
    REDUCE_MATERIAL,
    TRY_OTHER_CATEGORY,
    GOAL_REACHED,
    FIRST_SCAN
}

// A dónde lleva el botón de la acción. La presentación decide la etiqueta del botón y la
// navegación real; el dominio solo dice la intención.
enum class RecommendedActionDestination {
    SCAN,
    DIRECTIONS,
    ECOPOINTS,
    PROFILE,
    NONE
}

// Acción sugerida por el motor de recomendaciones (HU13 criterio 1). priority ordena la
// lista (mayor primero); en caso de empate decide el orden de RecommendedActionType. El
// dominio no arma textos: cada subtipo solo lleva los datos que la presentación necesita
// para armar el texto con strings.xml y plurals.
sealed class RecommendedAction(
    val type: RecommendedActionType,
    val priority: Int,
    val destination: RecommendedActionDestination
) {
    data class GoalBehind(val missingKg: Double, val daysLeft: Int, val isUrgent: Boolean) :
        RecommendedAction(
            type = RecommendedActionType.GOAL_BEHIND,
            priority = if (isUrgent) PRIORITY_GOAL_BEHIND_URGENT else PRIORITY_GOAL_BEHIND,
            destination = RecommendedActionDestination.SCAN
        )

    data class StreakAtRisk(val streakDays: Int) : RecommendedAction(
        type = RecommendedActionType.STREAK_AT_RISK,
        priority = PRIORITY_STREAK_AT_RISK,
        destination = RecommendedActionDestination.SCAN
    )

    data class VisitCollectionPoint(val point: CollectionPoint, val material: WasteCategory) :
        RecommendedAction(
            type = RecommendedActionType.VISIT_COLLECTION_POINT,
            priority = PRIORITY_VISIT_COLLECTION_POINT,
            destination = RecommendedActionDestination.DIRECTIONS
        )

    data class BadgeClose(val badge: Badge) : RecommendedAction(
        type = RecommendedActionType.BADGE_CLOSE,
        priority = PRIORITY_BADGE_CLOSE,
        destination = RecommendedActionDestination.ECOPOINTS
    )

    data class LevelClose(val levelProgress: EcoPointsLevelProgress) : RecommendedAction(
        type = RecommendedActionType.LEVEL_CLOSE,
        priority = PRIORITY_LEVEL_CLOSE,
        destination = RecommendedActionDestination.ECOPOINTS
    )

    data class ReduceMaterial(val category: WasteCategory) : RecommendedAction(
        type = RecommendedActionType.REDUCE_MATERIAL,
        priority = PRIORITY_REDUCE_MATERIAL,
        destination = RecommendedActionDestination.NONE
    )

    data class TryOtherCategory(val category: WasteCategory, val pointsPerKg: Int) : RecommendedAction(
        type = RecommendedActionType.TRY_OTHER_CATEGORY,
        priority = PRIORITY_TRY_OTHER_CATEGORY,
        destination = RecommendedActionDestination.SCAN
    )

    data class GoalReached(val profileGoalKg: Int, val suggestsRaisingGoal: Boolean) : RecommendedAction(
        type = RecommendedActionType.GOAL_REACHED,
        priority = PRIORITY_GOAL_REACHED,
        destination = RecommendedActionDestination.PROFILE
    )

    data object FirstScan : RecommendedAction(
        type = RecommendedActionType.FIRST_SCAN,
        priority = PRIORITY_FIRST_SCAN,
        destination = RecommendedActionDestination.SCAN
    )

    companion object {
        const val PRIORITY_GOAL_BEHIND_URGENT = 90
        const val PRIORITY_STREAK_AT_RISK = 85
        const val PRIORITY_VISIT_COLLECTION_POINT = 75
        const val PRIORITY_BADGE_CLOSE = 70
        const val PRIORITY_LEVEL_CLOSE = 65
        const val PRIORITY_GOAL_BEHIND = 60
        const val PRIORITY_REDUCE_MATERIAL = 50
        const val PRIORITY_TRY_OTHER_CATEGORY = 40
        const val PRIORITY_GOAL_REACHED = 30
        const val PRIORITY_FIRST_SCAN = 0

        const val MAX_ACTIONS = 5
    }
}
