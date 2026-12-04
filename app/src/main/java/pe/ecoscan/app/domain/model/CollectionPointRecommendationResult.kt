package pe.ecoscan.app.domain.model

// Resultado de buscar el punto de acopio más conveniente (HU13 criterio 4).
sealed class CollectionPointRecommendationResult {
    data class Recommended(
        val ranking: CollectionPointRanking,
        val predictedMaterial: WasteCategory?,
        // true cuando los puntos vienen de lo guardado en el dispositivo (sin conexión).
        val isStale: Boolean
    ) : CollectionPointRecommendationResult()

    data object LocationUnavailable : CollectionPointRecommendationResult()
    data object NoPointsNearby : CollectionPointRecommendationResult()
    data class Error(val message: String) : CollectionPointRecommendationResult()
}
