package pe.ecoscan.app.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.core.common.ErrorType
import pe.ecoscan.app.core.common.Resource
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.MaterialPrediction
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.model.UserProfile
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.model.WeeklyGoalInsight
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.CollectionPointRepository
import pe.ecoscan.app.domain.repository.LocationRepository
import pe.ecoscan.app.domain.repository.ProfileRepository
import pe.ecoscan.app.domain.repository.WasteRecordRepository
import java.util.concurrent.TimeUnit

class BuildEcoBotContextUseCaseTest {

    private val authRepository = mockk<AuthRepository>()
    private val profileRepository = mockk<ProfileRepository>()
    private val wasteRecordRepository = mockk<WasteRecordRepository>()
    private val locationRepository = mockk<LocationRepository>()
    private val collectionPointRepository = mockk<CollectionPointRepository>()
    private val getEcoPointsSummaryUseCase = mockk<GetEcoPointsSummaryUseCase>()
    private val getHabitInsightsUseCase = mockk<GetHabitInsightsUseCase>()

    private val useCase = BuildEcoBotContextUseCase(
        authRepository,
        profileRepository,
        wasteRecordRepository,
        locationRepository,
        collectionPointRepository,
        getEcoPointsSummaryUseCase,
        getHabitInsightsUseCase
    )

    private val now = 1_800_000_000_000L
    private val day = TimeUnit.DAYS.toMillis(1)
    private val lima = GeoPoint(-12.1, -77.0)

    private val records = listOf(
        WasteRecord("1", WasteCategory.PLASTIC, 1.0, 15, now - 1 * day),
        WasteRecord("2", WasteCategory.PLASTIC, 2.0, 30, now - 5 * day),
        WasteRecord("3", WasteCategory.GLASS, 1.5, 30, now - 10 * day),
        // Más de 30 días: cuenta para los totales pero no para "últimos 30 días".
        WasteRecord("4", WasteCategory.METAL, 5.0, 125, now - 60 * day)
    )

    private fun point(id: String, distance: Int) = CollectionPoint(
        id = id, name = id, location = lima, address = null, openingHours = null,
        acceptedMaterials = setOf(WasteCategory.PLASTIC), distanceMeters = distance
    )

    private val insights = HabitInsights(
        weeklyGoal = WeeklyGoalInsight(
            goalKg = 3.5, profileGoalKg = 8, currentWeekKg = 1.0, progress = 0.3f,
            paceKg = 2.0, reachesProfileGoal = false
        ),
        materialPrediction = MaterialPrediction(
            category = WasteCategory.GLASS, share = 0.5f, forecastKg = 1.5, recordsInWindow = 4
        )
    )

    private fun givenSession(
        profile: UserProfile? = UserProfile(
            uid = "uid-1", email = "ana@ecoscan.pe", displayName = "Ana Torres",
            district = "Miraflores", weeklyGoalKg = 8
        )
    ) {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe", true))
        every { profileRepository.observeProfile("uid-1") } returns flowOf(profile)
        every { wasteRecordRepository.getWasteRecords() } returns flowOf(records)
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        // Mismo balance que antes sumaba records.points (15+30+30+125), para no cambiar
        // las aserciones existentes.
        every { getEcoPointsSummaryUseCase() } returns
                flowOf(EcoPointsSummary(scanPoints = 200, reportPoints = 0, redeemedPoints = 0))
    }

    @Test
    fun `reune el perfil y las estadisticas del historial`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)

        val context = useCase("¿Cómo reciclo vidrio?", now)

        assertEquals("Ana Torres", context.userName)
        assertEquals("Miraflores", context.district)
        assertEquals(8, context.weeklyGoalKg)
        assertEquals(3.5, context.adjustedWeeklyGoalKg)
        assertEquals(WasteCategory.GLASS, context.predictedMaterial)
        assertEquals(lima, context.location)
        assertEquals(200, context.totalPoints)
        assertEquals(4, context.totalRecords)
        assertEquals(4.5, context.kgLast30Days, 0.0001)
        assertEquals(
            mapOf(WasteCategory.PLASTIC to 3.0, WasteCategory.GLASS to 1.5),
            context.kgByCategoryLast30Days
        )
    }

    @Test
    fun `los registros recientes van del mas nuevo al mas antiguo`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)

        val context = useCase("hola", now)

        assertEquals(listOf("1", "2", "3", "4"), context.recentRecords.map { it.id })
    }

    @Test
    fun `sin perfil el nombre y el distrito quedan vacios`() = runTest {
        givenSession(profile = null)
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)

        val context = useCase("hola", now)

        assertNull(context.userName)
        assertNull(context.district)
        assertNull(context.weeklyGoalKg)
    }

    @Test
    fun `sin ubicacion el contexto sigue funcionando y no consulta puntos`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.failure(IllegalStateException("sin GPS"))

        val context = useCase("¿Dónde dejo mis pilas?", now)

        assertNull(context.location)
        assertTrue(context.nearbyPoints.isEmpty())
        coVerify(exactly = 0) { collectionPointRepository.getNearbyPoints(any(), any()) }
    }

    @Test
    fun `una pregunta sobre lugares consulta los 3 puntos mas cercanos`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)
        coEvery { collectionPointRepository.getNearbyPoints(lima, 3_000) } returns Resource.Success(
            listOf(point("a", 100), point("b", 200), point("c", 300), point("d", 400), point("e", 500))
        )

        val context = useCase("¿Dónde dejo mis pilas?", now)

        assertEquals(listOf("a", "b", "c"), context.nearbyPoints.map { it.id })
    }

    @Test
    fun `una pregunta que no es sobre lugares no consulta puntos de acopio`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)

        val context = useCase("¿Cómo reciclo una botella de vidrio?", now)

        assertTrue(context.nearbyPoints.isEmpty())
        coVerify(exactly = 0) { collectionPointRepository.getNearbyPoints(any(), any()) }
    }

    @Test
    fun `si la consulta de puntos falla el contexto no los incluye`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)
        coEvery { collectionPointRepository.getNearbyPoints(any(), any()) } returns
                Resource.Error("Sin conexión a internet.", ErrorType.NO_CONNECTION)

        val context = useCase("¿Dónde hay un punto de acopio?", now)

        assertTrue(context.nearbyPoints.isEmpty())
    }

    @Test
    fun `si el saldo de Firestore no llega a tiempo usa la suma de los escaneos`() = runTest {
        givenSession()
        coEvery { locationRepository.getCurrentLocation() } returns Result.success(lima)
        // Sin conexión, el saldo de Firestore puede tardar en emitir: aquí nunca emite.
        every { getEcoPointsSummaryUseCase() } returns flow<EcoPointsSummary> { awaitCancellation() }

        val context = useCase("hola", now)

        // 15 + 30 + 30 + 125 puntos de los registros guardados en Room.
        assertEquals(200, context.totalPoints)
    }

    @Test
    fun `sin sesion el contexto usa solo el historial local`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)
        every { wasteRecordRepository.getWasteRecords() } returns flowOf(emptyList())
        every { getEcoPointsSummaryUseCase() } returns flowOf(EcoPointsSummary(0, 0, 0))
        coEvery { locationRepository.getCurrentLocation() } returns Result.failure(SecurityException())

        val context = useCase("hola", now)

        assertNull(context.userName)
        assertEquals(0, context.totalRecords)
    }
}