package pe.ecoscan.app.presentation.rewards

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.usecase.ClaimReportPointsUseCase
import pe.ecoscan.app.domain.usecase.GetEcoPointsSummaryUseCase
import pe.ecoscan.app.domain.usecase.GetMyRedemptionsUseCase
import pe.ecoscan.app.domain.usecase.GetRewardCatalogUseCase
import pe.ecoscan.app.domain.usecase.RedeemRewardResult
import pe.ecoscan.app.domain.usecase.RedeemRewardUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RewardsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeDispatcherProvider = object : DispatcherProvider {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
    }

    private val affordable = Reward(id = "r1", title = "Entrada al zoológico", description = "", cost = 100, active = true)
    private val expensive = Reward(id = "r2", title = "Bicicleta reciclada", description = "", cost = 500, active = true)

    private val getEcoPointsSummaryUseCase = mockk<GetEcoPointsSummaryUseCase>()
    private val getRewardCatalogUseCase = mockk<GetRewardCatalogUseCase>()
    private val getMyRedemptionsUseCase = mockk<GetMyRedemptionsUseCase>()
    private val redeemRewardUseCase = mockk<RedeemRewardUseCase>()
    private val claimReportPointsUseCase = mockk<ClaimReportPointsUseCase>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getEcoPointsSummaryUseCase() } returns flowOf(EcoPointsSummary(scanPoints = 150, reportPoints = 0, redeemedPoints = 0))
        every { getRewardCatalogUseCase() } returns flowOf(listOf(affordable, expensive))
        every { getMyRedemptionsUseCase() } returns flowOf(emptyList())
        coEvery { claimReportPointsUseCase() } returns 0
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun buildViewModel() = RewardsViewModel(
        getEcoPointsSummaryUseCase,
        getRewardCatalogUseCase,
        getMyRedemptionsUseCase,
        redeemRewardUseCase,
        claimReportPointsUseCase,
        fakeDispatcherProvider
    )

    @Test
    fun `muestra el catalogo ordenado tal como lo da el repositorio`() = runTest {
        val viewModel = buildViewModel()

        viewModel.uiState.test {
            assertTrue(awaitItem().isLoading)
            advanceUntilIdle()
            val state = awaitItem()
            assertEquals(150, state.balance)
            assertEquals(listOf(affordable, expensive), state.catalog.map { it.reward })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `desactiva lo que no alcanza y dice cuanto falta`() = runTest {
        val viewModel = buildViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()
            val state = awaitItem()
            val affordableOption = state.catalog.first { it.reward.id == "r1" }
            val expensiveOption = state.catalog.first { it.reward.id == "r2" }

            assertTrue(affordableOption.canAfford)
            assertEquals(0, affordableOption.missingPoints)
            assertFalse(expensiveOption.canAfford)
            assertEquals(350, expensiveOption.missingPoints)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tras un canje exitoso pide abrir el QR`() = runTest {
        val transaction = PointTransaction(
            id = "t1",
            type = PointTransactionType.REDEMPTION,
            points = -100,
            sourceId = "r1",
            recordedAt = 123L,
            redemptionCode = "ECO-AB3C-7HKT"
        )
        coEvery { redeemRewardUseCase(any(), any()) } returns RedeemRewardResult.Success(transaction)
        val viewModel = buildViewModel()

        viewModel.uiState.test {
            awaitItem()
            advanceUntilIdle()
            awaitItem()

            viewModel.onRedeemRequested(affordable)
            assertEquals(affordable, awaitItem().pendingConfirmation)

            viewModel.onRedeemConfirmed()
            advanceUntilIdle()
            assertTrue(awaitItem().isRedeeming)
            val finalState = awaitItem()
            assertEquals("t1", finalState.openQrForTransactionId)
            assertEquals(null, finalState.pendingConfirmation)
            assertFalse(finalState.isRedeeming)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `si se cobraron reportes confirmados avisa cuantos EcoPuntos se ganaron`() = runTest {
        coEvery { claimReportPointsUseCase() } returns 50
        val viewModel = buildViewModel()
        // _uiState se actualiza por dos corrutinas independientes (catálogo y cobro) desde
        // el init, sin depender de que alguien observe uiState: se deja asentar antes de
        // suscribirse para leer directamente el estado final, ya con ambas actualizaciones.
        advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Ganaste 50 EcoPuntos por reportes confirmados", state.pointsClaimedMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onPointsClaimedMessageShown limpia el mensaje`() = runTest {
        coEvery { claimReportPointsUseCase() } returns 50
        val viewModel = buildViewModel()
        advanceUntilIdle()

        viewModel.onPointsClaimedMessageShown()

        assertEquals(null, viewModel.uiState.value.pointsClaimedMessage)
    }
}
