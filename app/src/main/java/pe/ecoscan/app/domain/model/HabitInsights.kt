package pe.ecoscan.app.domain.model

// Recomendaciones de la HU13 (parte 1: meta semanal y predicción de material) para el
// usuario con sesión. Lo combina GetHabitInsightsUseCase a partir de su historial y su perfil.
data class HabitInsights(
    val weeklyGoal: WeeklyGoalInsight,
    val materialPrediction: MaterialPrediction
)
