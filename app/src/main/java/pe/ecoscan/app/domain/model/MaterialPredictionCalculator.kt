package pe.ecoscan.app.domain.model

import kotlin.math.pow

// Predicción del material que más se desecha (HU13, criterio 3).
// category y share son null cuando no hay suficientes registros para predecir (menos de
// PREDICTION_MIN_RECORDS en los últimos PREDICTION_WINDOW_DAYS días); recordsInWindow dice
// cuántos lleva, para que la pantalla explique qué le falta.
// forecastKg es el ritmo del usuario (criterio 2): null si todavía no hay ritmo.
data class MaterialPrediction(
    val category: WasteCategory?,
    val share: Float?,
    val forecastKg: Double?,
    val recordsInWindow: Int
)

private const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L

// Función pura: cada registro de los últimos PREDICTION_WINDOW_DAYS días pesa sus kg por
// 0,5^(días de antigüedad / PREDICTION_HALF_LIFE_DAYS), así lo reciente pesa más. El material
// previsto es la categoría con más peso acumulado; su participación es su peso sobre el total.
fun calculateMaterialPrediction(
    records: List<WasteRecord>,
    paceKg: Double?,
    nowMillis: Long = System.currentTimeMillis()
): MaterialPrediction {
    val windowMillis = HabitInsightsConstants.PREDICTION_WINDOW_DAYS * MILLIS_PER_DAY
    val windowRecords = records.filter { nowMillis - it.recordedAt in 0..windowMillis }

    if (windowRecords.size < HabitInsightsConstants.PREDICTION_MIN_RECORDS) {
        return MaterialPrediction(
            category = null,
            share = null,
            forecastKg = null,
            recordsInWindow = windowRecords.size
        )
    }

    val weightByCategory = mutableMapOf<WasteCategory, Double>()
    windowRecords.forEach { record ->
        val ageDays = (nowMillis - record.recordedAt) / MILLIS_PER_DAY.toDouble()
        val decayedWeight = record.weightKg * 0.5.pow(ageDays / HabitInsightsConstants.PREDICTION_HALF_LIFE_DAYS)
        weightByCategory[record.category] = (weightByCategory[record.category] ?: 0.0) + decayedWeight
    }

    val topEntry = weightByCategory.maxBy { it.value }
    val totalWeight = weightByCategory.values.sum()
    val share = if (totalWeight > 0) (topEntry.value / totalWeight).toFloat() else 0f

    return MaterialPrediction(
        category = topEntry.key,
        share = share,
        forecastKg = paceKg,
        recordsInWindow = windowRecords.size
    )
}
