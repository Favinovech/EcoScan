package pe.ecoscan.app.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import pe.ecoscan.app.core.network.ConnectivityObserver
import pe.ecoscan.app.domain.model.CommunityReport
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.model.User
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.CommunityReportRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository

class ClaimReportPointsUseCaseTest {

    private val authRepository = mockk<AuthRepository>()
    private val communityReportRepository = mockk<CommunityReportRepository>()
    private val ecoPointsRepository = mockk<EcoPointsRepository>()
    private val connectivityObserver = mockk<ConnectivityObserver>()
    private val useCase = ClaimReportPointsUseCase(
        authRepository,
        communityReportRepository,
        ecoPointsRepository,
        connectivityObserver
    )

    private fun report(id: String, isApproved: Boolean) = CommunityReport(id = id, userId = "uid-1", isApproved = isApproved)

    private fun transaction(sourceId: String) = PointTransaction(
        id = sourceId,
        type = PointTransactionType.REPORT_APPROVED,
        points = PointTransaction.REPORT_APPROVED_POINTS,
        sourceId = sourceId,
        recordedAt = 123L
    )

    private fun givenSession(online: Boolean = true) {
        every { authRepository.currentUser } returns flowOf(User("uid-1", "ana@ecoscan.pe"))
        every { connectivityObserver.isOnline } returns flowOf(online)
    }

    @Test
    fun `sin sesion no crea nada`() = runTest {
        every { authRepository.currentUser } returns flowOf(null)

        val claimed = useCase()

        assertEquals(0, claimed)
        coVerify(exactly = 0) { ecoPointsRepository.recordReportApproved(any(), any(), any()) }
    }

    @Test
    fun `sin conexion no crea nada`() = runTest {
        givenSession(online = false)

        val claimed = useCase()

        assertEquals(0, claimed)
        coVerify(exactly = 0) { ecoPointsRepository.recordReportApproved(any(), any(), any()) }
    }

    @Test
    fun `sin reportes confirmados no crea nada`() = runTest {
        givenSession()
        every { communityReportRepository.getUserReports("uid-1") } returns
            flowOf(listOf(report("r1", isApproved = false)))
        every { ecoPointsRepository.observeTransactions("uid-1") } returns flowOf(emptyList())

        val claimed = useCase()

        assertEquals(0, claimed)
        coVerify(exactly = 0) { ecoPointsRepository.recordReportApproved(any(), any(), any()) }
    }

    @Test
    fun `un reporte confirmado sin movimiento crea su REPORT_APPROVED`() = runTest {
        givenSession()
        every { communityReportRepository.getUserReports("uid-1") } returns
            flowOf(listOf(report("r1", isApproved = true)))
        every { ecoPointsRepository.observeTransactions("uid-1") } returns flowOf(emptyList())
        coEvery {
            ecoPointsRepository.recordReportApproved("uid-1", "r1", PointTransaction.REPORT_APPROVED_POINTS)
        } returns Result.success(Unit)

        val claimed = useCase()

        assertEquals(PointTransaction.REPORT_APPROVED_POINTS, claimed)
        coVerify(exactly = 1) {
            ecoPointsRepository.recordReportApproved("uid-1", "r1", PointTransaction.REPORT_APPROVED_POINTS)
        }
    }

    @Test
    fun `un reporte ya cobrado no vuelve a pagar`() = runTest {
        givenSession()
        every { communityReportRepository.getUserReports("uid-1") } returns
            flowOf(listOf(report("r1", isApproved = true)))
        every { ecoPointsRepository.observeTransactions("uid-1") } returns flowOf(listOf(transaction("r1")))

        val claimed = useCase()

        assertEquals(0, claimed)
        coVerify(exactly = 0) { ecoPointsRepository.recordReportApproved(any(), any(), any()) }
    }

    @Test
    fun `cobra solo los reportes confirmados pendientes y sigue si una escritura falla`() = runTest {
        givenSession()
        every { communityReportRepository.getUserReports("uid-1") } returns flowOf(
            listOf(
                report("r1", isApproved = true), // ya cobrado
                report("r2", isApproved = true), // pendiente, falla al escribir
                report("r3", isApproved = true), // pendiente, se cobra
                report("r4", isApproved = false) // sin confirmar
            )
        )
        every { ecoPointsRepository.observeTransactions("uid-1") } returns flowOf(listOf(transaction("r1")))
        coEvery {
            ecoPointsRepository.recordReportApproved("uid-1", "r2", PointTransaction.REPORT_APPROVED_POINTS)
        } returns Result.failure(IllegalStateException("sin permiso"))
        coEvery {
            ecoPointsRepository.recordReportApproved("uid-1", "r3", PointTransaction.REPORT_APPROVED_POINTS)
        } returns Result.success(Unit)

        val claimed = useCase()

        assertEquals(PointTransaction.REPORT_APPROVED_POINTS, claimed)
        coVerify(exactly = 0) { ecoPointsRepository.recordReportApproved("uid-1", "r1", any()) }
        coVerify(exactly = 1) { ecoPointsRepository.recordReportApproved("uid-1", "r2", any()) }
        coVerify(exactly = 1) { ecoPointsRepository.recordReportApproved("uid-1", "r3", any()) }
        coVerify(exactly = 0) { ecoPointsRepository.recordReportApproved("uid-1", "r4", any()) }
    }
}
