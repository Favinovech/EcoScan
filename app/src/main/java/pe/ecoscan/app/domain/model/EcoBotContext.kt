package pe.ecoscan.app.domain.model

// Datos del usuario con los que EcoBot personaliza sus respuestas (HU12): su historial de
// reciclaje y su ubicación. Se arma antes de cada pregunta (BuildEcoBotContextUseCase).
data class EcoBotContext(
    val userName: String? = null,
    val district: String? = null,
    // Ubicación actual; null si no hay permiso, el GPS está apagado o no se obtuvo a tiempo.
    val location: GeoPoint? = null,
    val totalPoints: Int = 0,
    val totalRecords: Int = 0,
    val weeklyGoalKg: Int? = null,
    // Meta ajustada de esta semana y material previsto (HU13, parte 4): mismos datos que
    // GetHabitInsightsUseCase calcula para la pantalla «Recomendaciones», distintos de
    // weeklyGoalKg (la meta fija del perfil) para que EcoBot no los confunda.
    val adjustedWeeklyGoalKg: Double? = null,
    val predictedMaterial: WasteCategory? = null,
    // Reciclado en los últimos 30 días.
    val kgLast30Days: Double = 0.0,
    val kgByCategoryLast30Days: Map<WasteCategory, Double> = emptyMap(),
    val recentRecords: List<WasteRecord> = emptyList(),
    // Puntos de acopio cercanos: solo se consultan cuando la pregunta es sobre dónde reciclar.
    val nearbyPoints: List<CollectionPoint> = emptyList()
)