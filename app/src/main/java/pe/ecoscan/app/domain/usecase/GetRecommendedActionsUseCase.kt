package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import pe.ecoscan.app.domain.model.CollectionPointRecommendationResult
import pe.ecoscan.app.domain.model.RecommendedAction
import pe.ecoscan.app.domain.model.calculateRecommendedActions
import pe.ecoscan.app.domain.model.currentRecyclingStreakDays
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

// Junta la meta semanal y la predicción de material (parte 1), el nivel y las insignias
// (HU10) y el historial del usuario con el resultado del punto recomendado (parte 2, que
// llega aparte porque depende de ubicación y red) y llama al motor de recomendaciones
// (HU13 criterio 1). Cada vez que cambia cualquier fuente, o se vuelve a invocar con un
// collectionPointResult distinto, la lista se recalcula.
class GetRecommendedActionsUseCase @Inject constructor(
    private val getHabitInsightsUseCase: GetHabitInsightsUseCase,
    private val getEcoPointsProgressUseCase: GetEcoPointsProgressUseCase,
    private val getWasteRecordsUseCase: GetWasteRecordsUseCase
) {
    operator fun invoke(
        collectionPointResult: CollectionPointRecommendationResult?,
        nowMillis: Long = System.currentTimeMillis()
    ): Flow<List<RecommendedAction>> =
        combine(
            getHabitInsightsUseCase(nowMillis),
            getEcoPointsProgressUseCase(),
            getWasteRecordsUseCase()
        ) { insights, ecoPointsProgress, records ->
            calculateRecommendedActions(
                insights = insights,
                ecoPointsProgress = ecoPointsProgress,
                currentStreakDays = currentRecyclingStreakDays(records.map { it.recordedAt }, nowMillis),
                records = records,
                collectionPointResult = collectionPointResult,
                now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), LIMA_ZONE)
            )
        }

    private companion object {
        val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
    }
}
