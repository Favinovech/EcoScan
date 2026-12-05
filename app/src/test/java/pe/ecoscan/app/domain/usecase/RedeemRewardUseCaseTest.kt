package pe.ecoscan.app.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.core.network.ConnectivityObserver
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.model.RedemptionOutcome
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import pe.ecoscan.app.domain.model.User
import kotlin.random.Random

class RedeemRewardUseCaseTest {

    private val authRepository = mockk<AuthRepository>()
    private val ecoPointsRepository = mockk<EcoPointsRepository>()
    private val connectivityObserver = mockk<ConnectivityObserver>()
    private val useCase = RedeemRewardUseCase(authRepository, ecoPointsRepository, connectivityObserver)

    private val reward = Reward(id = "r1", title = "Entrada al zoológico", description = "", cost = 100, active = true)

    private fun givenSession(balance: Int, online: Boolean = true) {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        every { connectivityObserver.isOnline } returns flowOf(online)
        every { ecoPointsRepository.observeSummary("uid-1") } returns
            flowOf(EcoPointsSummary(scanPoints = balance, reportPoints = 0, redeemedPoints = 0))
    }

    @Test
    fun `sin sesion no escribe nada`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)

        val result = useCase(reward)

        assertTrue(result is RedeemRewardResult.NoSession)
        coVerify(exactly = 0) { ecoPointsRepository.redeem(any(), any(), any()) }
    }

    @Test
    fun `sin conexion no escribe nada`() = runTest {
        givenSession(balance = 200, online = false)

        val result = useCase(reward)

        assertTrue(result is RedeemRewardResult.NoConnection)
        coVerify(exactly = 0) { ecoPointsRepository.redeem(any(), any(), any()) }
    }

    @Test
    fun `con saldo insuficiente no escribe nada`() = runTest {
        givenSession(balance = 50)

        val result = useCase(reward)

        assertTrue(result is RedeemRewardResult.InsufficientBalance)
        coVerify(exactly = 0) { ecoPointsRepository.redeem(any(), any(), any()) }
    }

    @Test
    fun `con exito escribe un REDEMPTION con el codigo generado y devuelve la transaccion`() = runTest {
        givenSession(balance = 200)
        coEvery { ecoPointsRepository.redeem("uid-1", reward, any()) } answers {
            val code = thirdArg<String>()
            Result.success(
                RedemptionOutcome.Success(
                    PointTransaction(
                        id = "t1",
                        type = PointTransactionType.REDEMPTION,
                        points = -reward.cost,
                        sourceId = reward.id,
                        recordedAt = 123L,
                        redemptionCode = code
                    )
                )
            )
        }

        val result = useCase(reward, random = Random(1))

        assertTrue(result is RedeemRewardResult.Success)
        val transaction = (result as RedeemRewardResult.Success).transaction
        assertTrue(transaction.points == -reward.cost)
        assertTrue(Regex("^ECO-[A-HJ-KM-NP-Z2-9]{4}-[A-HJ-KM-NP-Z2-9]{4}$").matches(transaction.redemptionCode.orEmpty()))
    }

    @Test
    fun `si la recompensa ya no esta disponible no la da por canjeada`() = runTest {
        givenSession(balance = 200)
        coEvery { ecoPointsRepository.redeem("uid-1", reward, any()) } returns
            Result.success(RedemptionOutcome.RewardUnavailable)

        val result = useCase(reward)

        assertTrue(result is RedeemRewardResult.RewardUnavailable)
    }

    @Test
    fun `si el repositorio falla devuelve error`() = runTest {
        givenSession(balance = 200)
        coEvery { ecoPointsRepository.redeem("uid-1", reward, any()) } returns
            Result.failure(IllegalStateException("fallo de Firestore"))

        val result = useCase(reward)

        assertTrue(result is RedeemRewardResult.Error)
    }
}
