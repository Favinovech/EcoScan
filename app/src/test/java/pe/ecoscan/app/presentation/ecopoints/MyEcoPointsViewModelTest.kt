package pe.ecoscan.app.presentation.ecopoints

import app.cash.turbine.test
import io.mockk.coEvery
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.domain.model.Badge
import pe.ecoscan.app.domain.model.BadgeId
import pe.ecoscan.app.domain.model.EcoPointsLevel
import pe.ecoscan.app.domain.model.EcoPointsLevelProgress
import pe.ecoscan.app.domain.model.EcoPointsProgress
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.usecase.ClaimReportPointsUseCase
import pe.ecoscan.app.domain.usecase.GetEcoPointsProgressUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class MyEcoPointsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getEcoPointsProgressUseCase = mockk<GetEcoPointsProgressUseCase>()
    private val claimReportPointsUseCase = mockk<ClaimReportPointsUseCase>()

    private val progress = EcoPointsProgress(
        summary = EcoPointsSummary(scanPoints = 150, reportPoints = 0, redeemedPoints = 20),
        levelProgress = EcoPointsLevelProgress.calculate(150),
        badges = listOf(Badge(BadgeId.FIRST_STEP, goal = 1, progress = 1))
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getEcoPointsProgressUseCase() } returns flowOf(progress)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState pasa de carga a contenido con el nivel y las insignias`() = runTest {
        coEvery { claimReportPointsUseCase() } returns 0

        val viewModel = MyEcoPointsViewModel(getEcoPointsProgressUseCase, claimReportPointsUseCase)

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            val state = awaitItem()
            assertEquals(130, state.balance)
            assertEquals(EcoPointsLevel.SPROUT, state.levelProgress?.currentLevel)
            assertTrue(state.badges.first { it.id == BadgeId.FIRST_STEP }.unlocked)
            assertNull(state.userMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `si se cobraron reportes confirmados avisa cuantos EcoPuntos se ganaron`() = runTest {
        coEvery { claimReportPointsUseCase() } returns 50

        // El cobro (init) corre en su propia corrutina, sin depender de que alguien
        // observe uiState; se resuelve antes de suscribirse para evitar la carrera entre
        // el combine inicial (mensaje aún nulo) y el cobro terminando después.
        val viewModel = MyEcoPointsViewModel(getEcoPointsProgressUseCase, claimReportPointsUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem() // estado inicial de carga
            val state = awaitItem()
            assertEquals("Ganaste 50 EcoPuntos por reportes confirmados", state.userMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clearUserMessage limpia el mensaje`() = runTest {
        coEvery { claimReportPointsUseCase() } returns 50

        val viewModel = MyEcoPointsViewModel(getEcoPointsProgressUseCase, claimReportPointsUseCase)
        advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem() // estado inicial de carga
            awaitItem() // con el mensaje de puntos ganados
            viewModel.clearUserMessage()
            assertNull(awaitItem().userMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
