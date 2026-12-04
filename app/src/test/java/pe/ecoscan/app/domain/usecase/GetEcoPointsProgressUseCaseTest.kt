package pe.ecoscan.app.domain.usecase

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.BadgeId
import pe.ecoscan.app.domain.model.EcoPointsLevel
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord

@OptIn(ExperimentalCoroutinesApi::class)
class GetEcoPointsProgressUseCaseTest {

    private val getEcoPointsSummaryUseCase = mockk<GetEcoPointsSummaryUseCase>()
    private val getWasteRecordsUseCase = mockk<GetWasteRecordsUseCase>()
    private val useCase = GetEcoPointsProgressUseCase(getEcoPointsSummaryUseCase, getWasteRecordsUseCase)

    @Test
    fun `combina el saldo y el historial en el nivel y las insignias`() = runTest {
        every { getEcoPointsSummaryUseCase() } returns flowOf(EcoPointsSummary(scanPoints = 120, reportPoints = 0, redeemedPoints = 0))
        every { getWasteRecordsUseCase() } returns flowOf(
            listOf(WasteRecord("1", WasteCategory.PLASTIC, weightKg = 1.0, points = 120, recordedAt = 0L))
        )

        val progress = useCase().first()

        assertEquals(EcoPointsLevel.SPROUT, progress.levelProgress.currentLevel)
        assertTrue(progress.badges.first { it.id == BadgeId.FIRST_STEP }.unlocked)
    }

    @Test
    fun `el nivel usa los puntos ganados y no baja al canjear`() = runTest {
        every { getEcoPointsSummaryUseCase() } returns flowOf(
            EcoPointsSummary(scanPoints = 150, reportPoints = 0, redeemedPoints = 140)
        )
        every { getWasteRecordsUseCase() } returns flowOf(emptyList())

        val progress = useCase().first()

        assertEquals(10, progress.summary.balance)
        assertEquals(EcoPointsLevel.SPROUT, progress.levelProgress.currentLevel)
    }
}
