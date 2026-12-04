package pe.ecoscan.app.domain.usecase

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.domain.model.EcoPointsLevelProgress
import pe.ecoscan.app.domain.model.EcoPointsProgress
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.MaterialPrediction
import pe.ecoscan.app.domain.model.RecommendedAction
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.model.WeeklyGoalInsight

// Las reglas en sí ya se prueban en RecommendedActionsEngineTest; aquí solo se verifica que
// el use case junta las fuentes y se recalcula cuando cambia cualquiera de ellas.
class GetRecommendedActionsUseCaseTest {

    private val getHabitInsightsUseCase = mockk<GetHabitInsightsUseCase>()
    private val getEcoPointsProgressUseCase = mockk<GetEcoPointsProgressUseCase>()
    private val getWasteRecordsUseCase = mockk<GetWasteRecordsUseCase>()
    private val recordsFlow = MutableStateFlow<List<WasteRecord>>(emptyList())

    private lateinit var useCase: GetRecommendedActionsUseCase

    // Meta ya cumplida: con el historial vacío es la única acción, lo que deja clara
    // cualquier acción nueva que aparezca al cambiar los registros.
    private val insights = HabitInsights(
        weeklyGoal = WeeklyGoalInsight(
            goalKg = 5.0,
            profileGoalKg = 5,
            currentWeekKg = 5.0,
            progress = 1f,
            paceKg = null,
            reachesProfileGoal = false
        ),
        materialPrediction = MaterialPrediction(category = null, share = null, forecastKg = null, recordsInWindow = 0)
    )

    private val ecoPointsProgress = EcoPointsProgress(
        summary = EcoPointsSummary(scanPoints = 0, reportPoints = 0, redeemedPoints = 0),
        levelProgress = EcoPointsLevelProgress.calculate(0),
        badges = emptyList()
    )

    @Before
    fun setUp() {
        every { getHabitInsightsUseCase(any()) } returns MutableStateFlow(insights)
        every { getEcoPointsProgressUseCase() } returns MutableStateFlow(ecoPointsProgress)
        every { getWasteRecordsUseCase() } returns recordsFlow
        useCase = GetRecommendedActionsUseCase(
            getHabitInsightsUseCase = getHabitInsightsUseCase,
            getEcoPointsProgressUseCase = getEcoPointsProgressUseCase,
            getWasteRecordsUseCase = getWasteRecordsUseCase
        )
    }

    @Test
    fun `junta las fuentes y llama al motor`() = runTest {
        useCase(collectionPointResult = null, nowMillis = FIXED_NOW_MILLIS).test {
            assertEquals(
                listOf(RecommendedAction.GoalReached(profileGoalKg = 5, suggestsRaisingGoal = false)),
                awaitItem()
            )
        }
    }

    @Test
    fun `la lista se recalcula cuando cambian los registros`() = runTest {
        useCase(collectionPointResult = null, nowMillis = FIXED_NOW_MILLIS).test {
            awaitItem() // meta cumplida, sin más historial

            val yesterday = FIXED_NOW_MILLIS - MILLIS_PER_DAY
            recordsFlow.value = listOf(
                WasteRecord("1", WasteCategory.PLASTIC, 1.0, 10, yesterday),
                WasteRecord("2", WasteCategory.GLASS, 1.0, 10, yesterday),
                WasteRecord("3", WasteCategory.PAPER, 1.0, 10, yesterday),
                WasteRecord("4", WasteCategory.METAL, 1.0, 10, yesterday),
                WasteRecord("5", WasteCategory.ORGANIC, 1.0, 10, yesterday)
            )

            val updated = awaitItem()
            assertTrue(updated.any { it is RecommendedAction.TryOtherCategory })
        }
    }

    private companion object {
        const val FIXED_NOW_MILLIS = 1_767_000_000_000L
        const val MILLIS_PER_DAY = 24 * 60 * 60 * 1000L
    }
}
