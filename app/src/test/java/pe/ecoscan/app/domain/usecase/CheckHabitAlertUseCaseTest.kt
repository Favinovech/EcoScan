package pe.ecoscan.app.domain.usecase

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.data.repository.FakeAuthRepository
import pe.ecoscan.app.data.repository.FakeProfileRepository
import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.model.UserProfile
import pe.ecoscan.app.domain.notification.HabitAlertNotifier
import pe.ecoscan.app.domain.preferences.HabitAlertPreferences
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class CheckHabitAlertUseCaseTest {

    private val lima = ZoneId.of("America/Lima")
    private val authRepository = FakeAuthRepository()
    private val profileRepository = FakeProfileRepository()
    private val getHabitAlertUseCase = mockk<GetHabitAlertUseCase>()
    private val habitAlertPreferences = FakeHabitAlertPreferences()
    private val habitAlertNotifier = FakeHabitAlertNotifier()

    private val now = LocalDate.of(2026, 3, 22)
    private val nowMillis = now.atTime(LocalTime.of(19, 0)).atZone(lima).toInstant().toEpochMilli()
    private val alert = HabitAlert.Inactivity(daysWithoutRecords = 5)

    private lateinit var useCase: CheckHabitAlertUseCase

    private fun millisDaysAgo(days: Long) =
        now.minusDays(days).atTime(LocalTime.of(19, 0)).atZone(lima).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        useCase = CheckHabitAlertUseCase(
            authRepository, profileRepository, getHabitAlertUseCase, habitAlertPreferences, habitAlertNotifier
        )
    }

    private suspend fun givenSessionWithAlert(notificationsEnabled: Boolean = true, alertOrNull: HabitAlert? = alert) {
        authRepository.signInWithEmail("ana@ecoscan.pe", "secreto")
        profileRepository.profileFlow.value = UserProfile(
            uid = "fake-user-123", email = "ana@ecoscan.pe", notificationsEnabled = notificationsEnabled
        )
        every { getHabitAlertUseCase(any()) } returns flowOf(alertOrNull)
    }

    @Test
    fun `sin sesion no avisa`() = runTest {
        useCase(nowMillis)

        assertNull(habitAlertNotifier.lastAlert)
    }

    @Test
    fun `con las notificaciones apagadas no avisa`() = runTest {
        givenSessionWithAlert(notificationsEnabled = false)

        useCase(nowMillis)

        assertNull(habitAlertNotifier.lastAlert)
    }

    @Test
    fun `sin alerta detectada no avisa`() = runTest {
        givenSessionWithAlert(alertOrNull = null)

        useCase(nowMillis)

        assertNull(habitAlertNotifier.lastAlert)
    }

    @Test
    fun `con un aviso hace 2 dias no avisa`() = runTest {
        givenSessionWithAlert()
        habitAlertPreferences.setLastAlertAtMillis(millisDaysAgo(2))

        useCase(nowMillis)

        assertNull(habitAlertNotifier.lastAlert)
    }

    @Test
    fun `con el ultimo aviso hace 3 dias avisa y guarda la fecha`() = runTest {
        givenSessionWithAlert()
        habitAlertPreferences.setLastAlertAtMillis(millisDaysAgo(3))

        useCase(nowMillis)

        assertEquals(alert, habitAlertNotifier.lastAlert)
        assertEquals(nowMillis, habitAlertPreferences.lastAlertAtMillisFlow.value)
    }

    @Test
    fun `sin aviso previo avisa y guarda la fecha`() = runTest {
        givenSessionWithAlert()

        useCase(nowMillis)

        assertEquals(alert, habitAlertNotifier.lastAlert)
        assertEquals(nowMillis, habitAlertPreferences.lastAlertAtMillisFlow.value)
    }

    private class FakeHabitAlertPreferences : HabitAlertPreferences {
        val lastAlertAtMillisFlow = MutableStateFlow<Long?>(null)
        override val lastAlertAtMillis: Flow<Long?> = lastAlertAtMillisFlow.asStateFlow()

        override suspend fun setLastAlertAtMillis(valueMillis: Long) {
            lastAlertAtMillisFlow.value = valueMillis
        }
    }

    private class FakeHabitAlertNotifier : HabitAlertNotifier {
        var lastAlert: HabitAlert? = null

        override suspend fun notify(alert: HabitAlert) {
            lastAlert = alert
        }
    }
}
