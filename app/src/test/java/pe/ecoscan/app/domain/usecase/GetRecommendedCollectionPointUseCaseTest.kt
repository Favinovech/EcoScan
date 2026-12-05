package pe.ecoscan.app.domain.usecase

import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.core.common.ErrorType
import pe.ecoscan.app.core.common.Resource
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.CollectionPointRecommendationResult
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.WasteCategory
import java.time.ZoneId
import java.time.ZonedDateTime

private val AT = ZonedDateTime.of(2026, 1, 7, 10, 0, 0, 0, ZoneId.of("America/Lima"))
private val LIMA = GeoPoint(-12.1, -77.0)

private fun point(id: String, distanceMeters: Int, vararg materials: WasteCategory) = CollectionPoint(
    id = id,
    name = id,
    location = LIMA,
    address = null,
    openingHours = "24/7",
    acceptedMaterials = materials.toSet(),
    distanceMeters = distanceMeters
)

class GetRecommendedCollectionPointUseCaseTest {

    private val getCurrentLocationUseCase = mockk<GetCurrentLocationUseCase>()
    private val getNearbyCollectionPointsUseCase = mockk<GetNearbyCollectionPointsUseCase>()

    private val useCase = GetRecommendedCollectionPointUseCase(getCurrentLocationUseCase, getNearbyCollectionPointsUseCase)

    @Test
    fun `sin ubicacion devuelve LocationUnavailable`() = runTest {
        coEvery { getCurrentLocationUseCase() } returns Result.failure(SecurityException("sin permiso"))

        val result = useCase(WasteCategory.PLASTIC, AT)

        assertEquals(CollectionPointRecommendationResult.LocationUnavailable, result)
    }

    @Test
    fun `si la ubicacion tarda mas del limite devuelve LocationUnavailable`() = runTest {
        coEvery { getCurrentLocationUseCase() } coAnswers {
            delay(20_000)
            Result.success(LIMA)
        }

        val result = useCase(WasteCategory.PLASTIC, AT)

        assertEquals(CollectionPointRecommendationResult.LocationUnavailable, result)
    }

    @Test
    fun `sin puntos cerca devuelve NoPointsNearby`() = runTest {
        coEvery { getCurrentLocationUseCase() } returns Result.success(LIMA)
        coEvery { getNearbyCollectionPointsUseCase(LIMA, 5_000) } returns Resource.Success(emptyList())

        val result = useCase(WasteCategory.PLASTIC, AT)

        assertEquals(CollectionPointRecommendationResult.NoPointsNearby, result)
    }

    @Test
    fun `con puntos devuelve el recomendado con sus alternativas`() = runTest {
        coEvery { getCurrentLocationUseCase() } returns Result.success(LIMA)
        coEvery { getNearbyCollectionPointsUseCase(LIMA, 5_000) } returns Resource.Success(
            listOf(point("a", 100, WasteCategory.PLASTIC), point("b", 200))
        )

        val result = useCase(WasteCategory.PLASTIC, AT)

        assertTrue(result is CollectionPointRecommendationResult.Recommended)
        val recommended = result as CollectionPointRecommendationResult.Recommended
        assertEquals("a", recommended.ranking.best.collectionPoint.id)
        assertEquals(WasteCategory.PLASTIC, recommended.predictedMaterial)
        assertEquals(false, recommended.isStale)
    }

    @Test
    fun `con datos guardados marca isStale`() = runTest {
        coEvery { getCurrentLocationUseCase() } returns Result.success(LIMA)
        coEvery { getNearbyCollectionPointsUseCase(LIMA, 5_000) } returns
            Resource.Success(listOf(point("a", 100)), isStale = true)

        val result = useCase(null, AT)

        assertTrue(result is CollectionPointRecommendationResult.Recommended)
        assertEquals(true, (result as CollectionPointRecommendationResult.Recommended).isStale)
    }

    @Test
    fun `si la busqueda de puntos falla devuelve Error`() = runTest {
        coEvery { getCurrentLocationUseCase() } returns Result.success(LIMA)
        coEvery { getNearbyCollectionPointsUseCase(LIMA, 5_000) } returns
            Resource.Error("Sin conexión a internet.", ErrorType.NO_CONNECTION)

        val result = useCase(WasteCategory.PLASTIC, AT)

        assertEquals(CollectionPointRecommendationResult.Error("Sin conexión a internet."), result)
    }
}
