package pe.ecoscan.app.domain.model

// Constantes con nombre de la HU13 (recomendaciones y predicción de hábitos), en un solo
// lugar para que RecyclingPaceCalculator, WeeklyGoalCalculator y MaterialPredictionCalculator
// las compartan.
object HabitInsightsConstants {
    // Ritmo del usuario (promedio móvil exponencial semanal).
    const val PACE_EMA_ALPHA = 0.4
    const val PACE_MAX_WEEKS = 8
    const val PACE_MIN_WEEKS_WITH_RECORDS = 2

    // Meta ajustada de la semana.
    const val GOAL_ROUNDING_STEP_KG = 0.5
    const val GOAL_NO_PACE_FALLBACK_KG = 2.0
    const val GOAL_INCREASE_FACTOR = 1.15
    const val GOAL_MIN_INCREASE_KG = 0.5

    // Predicción del material que más se desecha.
    const val PREDICTION_WINDOW_DAYS = 90
    const val PREDICTION_HALF_LIFE_DAYS = 14.0
    const val PREDICTION_MIN_RECORDS = 3
}
