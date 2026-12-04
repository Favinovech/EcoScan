package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.withTimeoutOrNull
import pe.ecoscan.app.core.common.Resource
import pe.ecoscan.app.domain.model.CollectionPointRecommendationResult
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.rankCollectionPoints
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

// Punto de acopio más conveniente por horario, material previsto y cercanía (HU13
// criterio 4). La ubicación y la búsqueda de puntos son datos opcionales con límite de
// tiempo: si fallan, el resultado explica por qué en vez de romper la pantalla.
class GetRecommendedCollectionPointUseCase @Inject constructor(
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val getNearbyCollectionPointsUseCase: GetNearbyCollectionPointsUseCase
) {

    suspend operator fun invoke(
        predictedMaterial: WasteCategory?,
        now: ZonedDateTime = ZonedDateTime.now(ZoneId.of("America/Lima"))
    ): CollectionPointRecommendationResult {
        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            getCurrentLocationUseCase().getOrNull()
        } ?: return CollectionPointRecommendationResult.LocationUnavailable

        return when (val resource = getNearbyCollectionPointsUseCase(location, SEARCH_RADIUS_METERS)) {
            is Resource.Success -> {
                val ranking = rankCollectionPoints(resource.data, predictedMaterial, now)
                    ?: return CollectionPointRecommendationResult.NoPointsNearby
                CollectionPointRecommendationResult.Recommended(
                    ranking = ranking,
                    predictedMaterial = predictedMaterial,
                    isStale = resource.isStale
                )
            }

            is Resource.Error -> CollectionPointRecommendationResult.Error(resource.message)
            // El use case de búsqueda es suspend y nunca devuelve Loading; se cubre solo
            // por exhaustividad del when.
            Resource.Loading -> CollectionPointRecommendationResult.Error(UNEXPECTED_LOADING_MESSAGE)
        }
    }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 10_000L
        const val SEARCH_RADIUS_METERS = 5_000
        const val UNEXPECTED_LOADING_MESSAGE = "No se pudo obtener los puntos de acopio."
    }
}
