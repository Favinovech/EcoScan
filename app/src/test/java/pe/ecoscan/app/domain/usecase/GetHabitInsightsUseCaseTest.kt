package pe.ecoscan.app.domain.usecase

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.data.repository.FakeAuthRepository
import pe.ecoscan.app.data.repository.FakeProfileRepository
import pe.ecoscan.app.domain.model.UserProfile
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord

class GetHabitInsightsUseCaseTest {

    private val authRepository = FakeAuthRepository()
    private val profileRepository = FakeProfileRepository()
    private val getWasteRecordsUseCase = mockk<GetWasteRecordsUseCase>()
    private val recordsFlow = MutableStateFlow<List<WasteRecord>>(emptyList())

    private lateinit var useCase: GetHabitInsightsUseCase

    @Before
    fun setUp() {
        every { getWasteRecordsUseCase() } returns recordsFlow
        useCase = GetHabitInsightsUseCase(
            authRepository = authRepository,
            observeUserProfileUseCase = ObserveUserProfileUseCase(profileRepository),
            getWasteRecordsUseCase = getWasteRecordsUseCase
        )
    }

    @Test
    fun `sin registros el estado es vacio`() = runTest {
        authRepository.signInWithEmail("ana@ecoscan.pe", "secreto")
        profileRepository.profileFlow.value =
            UserProfile(uid = "fake-user-123", email = "ana@ecoscan.pe", weeklyGoalKg = 5)

        useCase().test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun `con historial combina el perfil y los registros`() = runTest {
        authRepository.signInWithEmail("ana@ecoscan.pe", "secreto")
        profileRepository.profileFlow.value =
            UserProfile(uid = "fake-user-123", email = "ana@ecoscan.pe", weeklyGoalKg = 5)
        recordsFlow.value = listOf(
            WasteRecord(
                id = "1",
                category = WasteCategory.PLASTIC,
                weightKg = 2.0,
                points = 10,
                recordedAt = System.currentTimeMillis()
            )
        )

        useCase().test {
            val insights = awaitItem()
            assertEquals(5, insights?.weeklyGoal?.profileGoalKg)
        }
    }
}
