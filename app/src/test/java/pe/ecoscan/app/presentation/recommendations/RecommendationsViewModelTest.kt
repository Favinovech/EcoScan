package pe.ecoscan.app.presentation.recommendations

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.MaterialPrediction
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WeeklyGoalInsight
import pe.ecoscan.app.domain.usecase.GetHabitInsightsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RecommendationsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getHabitInsightsUseCase = mockk<GetHabitInsightsUseCase>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState pasa de carga a contenido`() = runTest {
        val insights = HabitInsights(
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
        every { getHabitInsightsUseCase(any()) } returns flowOf(insights)

        val viewModel = RecommendationsViewModel(getHabitInsightsUseCase)

        viewModel.uiState.test {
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

        val viewModel = RecommendationsViewModel(getHabitInsightsUseCase)

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertNull(state.insights)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
