package pe.ecoscan.app.presentation.ecopoints

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.domain.model.Badge
import pe.ecoscan.app.domain.model.BadgeId
import pe.ecoscan.app.domain.model.EcoPointsLevel
import pe.ecoscan.app.domain.model.EcoPointsLevelProgress
import pe.ecoscan.app.domain.model.EcoPointsProgress
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.usecase.GetEcoPointsProgressUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class MyEcoPointsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getEcoPointsProgressUseCase = mockk<GetEcoPointsProgressUseCase>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState pasa de carga a contenido con el nivel y las insignias`() = runTest {
        val progress = EcoPointsProgress(
            summary = EcoPointsSummary(scanPoints = 150, reportPoints = 0, redeemedPoints = 20),
            levelProgress = EcoPointsLevelProgress.calculate(150),
            badges = listOf(Badge(BadgeId.FIRST_STEP, goal = 1, progress = 1))
        )
        every { getEcoPointsProgressUseCase() } returns flowOf(progress)

        val viewModel = MyEcoPointsViewModel(getEcoPointsProgressUseCase)

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            val state = awaitItem()
            assertEquals(130, state.balance)
            assertEquals(EcoPointsLevel.SPROUT, state.levelProgress?.currentLevel)
            assertTrue(state.badges.first { it.id == BadgeId.FIRST_STEP }.unlocked)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
