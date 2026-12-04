package pe.ecoscan.app.domain.model

import java.time.ZonedDateTime

data class RankedCollectionPoint(
    val collectionPoint: CollectionPoint,
    val openingStatus: OpeningHoursStatus
)

data class CollectionPointRanking(
    val best: RankedCollectionPoint,
    // Hasta 2 puntos, en orden de conveniencia.
    val alternatives: List<RankedCollectionPoint>
)

private const val MAX_ALTERNATIVES = 2

// Ordena los puntos de acopio por conveniencia (HU13 criterio 4), en este orden de
// prioridad: horario (abierto ahora > abre más tarde hoy > horario desconocido > cerrado
// por hoy), si recibe el material previsto (lo recibe > no especifica > no lo recibe), y
// por último la distancia. Devuelve el mejor punto y hasta 2 alternativas, o null si no
// hay puntos.
fun rankCollectionPoints(
    points: List<CollectionPoint>,
    predictedMaterial: WasteCategory?,
    at: ZonedDateTime
): CollectionPointRanking? {
    if (points.isEmpty()) return null

    val ranked = points
        .map { RankedCollectionPoint(it, interpretOpeningHours(it.openingHours, at)) }
        .sortedWith(
            compareBy(
                { it.openingStatus.rankingPriority() },
                { it.collectionPoint.materialRankingPriority(predictedMaterial) },
                { it.collectionPoint.distanceMeters }
            )
        )

    return CollectionPointRanking(
        best = ranked.first(),
        alternatives = ranked.drop(1).take(MAX_ALTERNATIVES)
    )
}

private fun OpeningHoursStatus.rankingPriority(): Int = when (this) {
    is OpeningHoursStatus.OpenNow -> 0
    is OpeningHoursStatus.OpensLaterToday -> 1
    OpeningHoursStatus.Unknown -> 2
    is OpeningHoursStatus.ClosedToday -> 3
}

private fun CollectionPoint.materialRankingPriority(predictedMaterial: WasteCategory?): Int = when {
    predictedMaterial == null -> 0
    acceptedMaterials.contains(predictedMaterial) -> 0
    acceptedMaterials.isEmpty() -> 1
    else -> 2
}
