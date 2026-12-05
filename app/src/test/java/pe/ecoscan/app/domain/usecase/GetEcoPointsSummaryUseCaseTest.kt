package pe.ecoscan.app.domain.usecase

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class GetEcoPointsSummaryUseCaseTest {

    private val authRepository = mockk<AuthRepository>()
    private val ecoPointsRepository = mockk<EcoPointsRepository>()
    private val useCase = GetEcoPointsSummaryUseCase(authRepository, ecoPointsRepository)

    @Test
    fun `con sesion observa el saldo del usuario`() = runTest {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        every { ecoPointsRepository.observeSummary("uid-1") } returns flowOf(EcoPointsSummary(100, 40, 15))

        val result = useCase().first()

        assertEquals(EcoPointsSummary(100, 40, 15), result)
    }

    @Test
    fun `sin sesion el saldo esta vacio`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)

        val result = useCase().first()

        assertEquals(EcoPointsSummary(0, 0, 0), result)
    }
}
