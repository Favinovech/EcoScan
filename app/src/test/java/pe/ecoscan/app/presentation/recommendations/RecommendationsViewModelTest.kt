package pe.ecoscan.app.presentation.recommendations

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.domain.model.CollectionPoint
import pe.ecoscan.app.domain.model.CollectionPointRanking
import pe.ecoscan.app.domain.model.CollectionPointRecommendationResult
import pe.ecoscan.app.domain.model.GeoPoint
import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.MaterialPrediction
import pe.ecoscan.app.domain.model.OpeningHoursStatus
import pe.ecoscan.app.domain.model.RankedCollectionPoint
import pe.ecoscan.app.domain.model.RecommendedAction
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WeeklyGoalInsight
import pe.ecoscan.app.domain.usecase.GetHabitAlertUseCase
import pe.ecoscan.app.domain.usecase.GetHabitInsightsUseCase
import pe.ecoscan.app.domain.usecase.GetRecommendedActionsUseCase
import pe.ecoscan.app.domain.usecase.GetRecommendedCollectionPointUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RecommendationsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getHabitInsightsUseCase = mockk<GetHabitInsightsUseCase>()
    private val getRecommendedCollectionPointUseCase = mockk<GetRecommendedCollectionPointUseCase>()
    private val getRecommendedActionsUseCase = mockk<GetRecommendedActionsUseCase>()
    private val getHabitAlertUseCase = mockk<GetHabitAlertUseCase>()

    private val insights = HabitInsights(
        weeklyGoal = WeeklyGoalInsight(
            goalKg = 2.5,
            profileGoalKg = 5,
            currentWeekKg = 1.0,
            progress = 0.4f,
            paceKg = 2.0,
            reachesProfileGoal = false
        ),
        materialPrediction = MaterialPrediction(
            category = WasteCategory.PLASTIC,
            share = 0.6f,
            forecastKg = 2.0,
            recordsInWindow = 5
        )
    )

    private val recommendedPoint = CollectionPointRecommendationResult.Recommended(
        ranking = CollectionPointRanking(
            best = RankedCollectionPoint(
                collectionPoint = CollectionPoint(
                    id = "1",
                    name = "Punto de acopio",
                    location = GeoPoint(-12.1, -77.0),
                    address = null,
                    openingHours = "24/7",
                    acceptedMaterials = setOf(WasteCategory.PLASTIC),
                    distanceMeters = 500
                ),
                openingStatus = OpeningHoursStatus.OpenNow(closesAt = null)
            ),
            alternatives = emptyList()
        ),
        predictedMaterial = WasteCategory.PLASTIC,
        isStale = false
    )

    private fun viewModel() = RecommendationsViewModel(
        getHabitInsightsUseCase,
        getRecommendedCollectionPointUseCase,
        getRecommendedActionsUseCase,
        getHabitAlertUseCase
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getRecommendedActionsUseCase(any(), any()) } returns flowOf(emptyList())
        every { getHabitAlertUseCase(any()) } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState pasa de carga a contenido`() = runTest {
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } returns recommendedPoint

        viewModel().uiState.test {
            assertTrue(awaitItem().isLoading)
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertNotNull(state.insights)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `uiState pasa al estado vacio cuando no hay historial`() = runTest {
        every { getHabitInsightsUseCase(any()) } returns flowOf(null)
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } returns
            CollectionPointRecommendationResult.NoPointsNearby

        viewModel().uiState.test {
            assertTrue(awaitItem().isLoading)
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertNull(state.insights)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // El mock suspende con un delay real (en tiempo virtual) para que la tarjeta se quede
    // observablemente en Loading hasta que el test decide avanzar el tiempo: así la
    // prueba no depende de en qué orden exacto el scheduler ejecuta las corrutinas.
    @Test
    fun `la tarjeta del punto recomendado empieza cargando y no bloquea el resto de la pantalla`() = runTest {
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } coAnswers {
            delay(1_000)
            recommendedPoint
        }

        viewModel().uiState.test {
            awaitItem() // isLoading = true
            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertNotNull(loaded.insights)
            assertEquals(RecommendedCollectionPointUiState.Loading, loaded.recommendedPointState)

            advanceTimeBy(1_000)
            runCurrent()

            val withPoint = awaitItem()
            assertEquals(
                RecommendedCollectionPointUiState.Loaded(recommendedPoint),
                withPoint.recommendedPointState
            )
            // El resto de la pantalla no cambió mientras cargaba el punto.
            assertEquals(loaded.insights, withPoint.insights)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `la tarjeta del punto recomendado pasa a cada estado del caso de uso`() = runTest {
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } coAnswers {
            delay(1_000)
            CollectionPointRecommendationResult.LocationUnavailable
        }

        viewModel().uiState.test {
            awaitItem() // isLoading = true
            val loaded = awaitItem() // insights listos, tarjeta en Loading
            assertEquals(RecommendedCollectionPointUiState.Loading, loaded.recommendedPointState)

            advanceTimeBy(1_000)
            runCurrent()

            val withLocationUnavailable = awaitItem()
            assertEquals(
                RecommendedCollectionPointUiState.Loaded(CollectionPointRecommendationResult.LocationUnavailable),
                withLocationUnavailable.recommendedPointState
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reintentar vuelve a cargar la tarjeta del punto recomendado`() = runTest {
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        var attempt = 0
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } coAnswers {
            delay(1_000)
            attempt++
            if (attempt == 1) CollectionPointRecommendationResult.NoPointsNearby else recommendedPoint
        }

        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitItem() // isLoading = true
            awaitItem() // insights listos, tarjeta en Loading

            advanceTimeBy(1_000)
            runCurrent()
            val firstResult = awaitItem()
            assertEquals(
                RecommendedCollectionPointUiState.Loaded(CollectionPointRecommendationResult.NoPointsNearby),
                firstResult.recommendedPointState
            )

            viewModel.loadRecommendedPoint()
            val retrying = awaitItem()
            assertEquals(RecommendedCollectionPointUiState.Loading, retrying.recommendedPointState)

            advanceTimeBy(1_000)
            runCurrent()
            val retried = awaitItem()
            assertEquals(RecommendedCollectionPointUiState.Loaded(recommendedPoint), retried.recommendedPointState)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `recommendedActions se recalcula cuando llega el punto recomendado`() = runTest {
        val actionWithoutPoint = listOf(RecommendedAction.FirstScan)
        val actionWithPoint = listOf(
            RecommendedAction.VisitCollectionPoint(
                point = recommendedPoint.ranking.best.collectionPoint,
                material = WasteCategory.PLASTIC
            )
        )

        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        every { getRecommendedActionsUseCase(any(), any()) } answers {
            if (firstArg<CollectionPointRecommendationResult?>() == null) {
                flowOf(actionWithoutPoint)
            } else {
                flowOf(actionWithPoint)
            }
        }
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } coAnswers {
            delay(1_000)
            recommendedPoint
        }

        viewModel().uiState.test {
            awaitItem() // isLoading = true
            val loaded = awaitItem() // insights listos, tarjeta en Loading
            assertEquals(actionWithoutPoint, loaded.recommendedActions)

            advanceTimeBy(1_000)
            runCurrent()

            // El punto recomendado (recommendedPointState) y las acciones (recommendedActionsFlow,
            // que depende de él vía flatMapLatest) se actualizan en eventos separados: se agotan
            // los emitidos hasta ahora y se toma el más reciente en vez de asumir uno solo.
            val withPoint = expectMostRecentItem()
            assertEquals(actionWithPoint, withPoint.recommendedActions)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `uiState expone la alerta de habitos cuando hay caida o inactividad`() = runTest {
        val alert = HabitAlert.Inactivity(daysWithoutRecords = 5)
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        every { getHabitAlertUseCase(any()) } returns flowOf(alert)
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } returns
            CollectionPointRecommendationResult.NoPointsNearby

        viewModel().uiState.test {
            awaitItem() // isLoading = true
            val loaded = awaitItem()
            assertEquals(alert, loaded.habitAlert)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `uiState no tiene alerta de habitos cuando no hay caida ni inactividad`() = runTest {
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)
        coEvery { getRecommendedCollectionPointUseCase(any(), any()) } returns
            CollectionPointRecommendationResult.NoPointsNearby

        viewModel().uiState.test {
            awaitItem() // isLoading = true
            val loaded = awaitItem()
            assertNull(loaded.habitAlert)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
