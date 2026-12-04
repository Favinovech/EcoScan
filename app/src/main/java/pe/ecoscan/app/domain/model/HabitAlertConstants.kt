package pe.ecoscan.app.domain.model

// Constantes con nombre de la detección de alertas de hábitos (HU13 criterio 5), en un solo
// lugar para que HabitAlertDetector, CheckHabitAlertUseCase y HabitAlertScheduler las compartan.
object HabitAlertConstants {
    // Base del ritmo del usuario (promedio de días con registro por semana).
    const val MIN_COMPLETE_WEEKS = 2
    const val MAX_BASE_WEEKS = 4
    const val RECENT_WINDOW_DAYS = 7L

    // Umbrales de la detección.
    const val DROP_MIN_BASE_DAYS_PER_WEEK = 2.0
    const val INACTIVITY_MIN_BASE_DAYS_PER_WEEK = 1.0
    const val INACTIVITY_MIN_DAYS_WITHOUT_RECORDS = 5

    // Límite de avisos y hora del Worker diario.
    const val MIN_DAYS_BETWEEN_ALERTS = 3
    const val DAILY_ALERT_HOUR_LIMA = 19
}
