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
import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.model.WasteCategory
import pe.ecoscan.app.domain.model.WasteRecord
import pe.ecoscan.app.domain.model.detectHabitAlert
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class GetHabitAlertUseCaseTest {

    private val lima = ZoneId.of("America/Lima")
    private val authRepository = FakeAuthRepository()
    private val getWasteRecordsUseCase = mockk<GetWasteRecordsUseCase>()
    private val recordsFlow = MutableStateFlow<List<WasteRecord>>(emptyList())

    private lateinit var useCase: GetHabitAlertUseCase

    private fun millisAt(date: LocalDate) = date.atTime(LocalTime.of(8, 0)).atZone(lima).toInstant().toEpochMilli()

    private fun record(date: LocalDate, id: String = date.toString()) =
        WasteRecord(id = id, category = WasteCategory.PLASTIC, weightKg = 1.0, points = 10, recordedAt = millisAt(date))

    @Before
    fun setUp() {
        every { getWasteRecordsUseCase() } returns recordsFlow
        useCase = GetHabitAlertUseCase(authRepository, getWasteRecordsUseCase)
    }

    @Test
    fun `sin registros no hay alerta`() = runTest {
        authRepository.signInWithEmail("ana@ecoscan.pe", "secreto")
        val nowMillis = millisAt(LocalDate.of(2026, 3, 22))

        useCase(nowMillis).test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun `sin sesion el flow no emite`() = runTest {
        recordsFlow.value = listOf(record(LocalDate.of(2026, 3, 1)))

        useCase().test {
            expectNoEvents()
        }
    }

    @Test
    fun `con el historial detecta la misma alerta que detectHabitAlert`() = runTest {
        authRepository.signInWithEmail("ana@ecoscan.pe", "secreto")
        val now = LocalDate.of(2026, 3, 22)
        val nowMillis = millisAt(now)
        val currentWeekStart = now.minusDays(6)

        // 4 semanas base con 1 día de registro cada una (base = 1.0) y el último registro 5
        // días antes de hoy: misma forma que HabitAlertDetectorTest, para confirmar que el
        // caso de uso expone la misma alerta.
        val baseWeeks = (1..4).map { weekOffset -> record(currentWeekStart.minusDays(7L * weekOffset)) }
        val records = baseWeeks + record(currentWeekStart.plusDays(1))
        recordsFlow.value = records

        val expected = detectHabitAlert(records, nowMillis, lima)
        check(expected is HabitAlert.Inactivity) { "la fixture debería detectar inactividad" }

        useCase(nowMillis).test {
            assertEquals(expected, awaitItem())
        }
    }

    @Test
    fun `al cambiar el historial el flow recalcula la alerta`() = runTest {
        authRepository.signInWithEmail("ana@ecoscan.pe", "secreto")
        val nowMillis = millisAt(LocalDate.of(2026, 3, 22))
        recordsFlow.value = emptyList()

        useCase(nowMillis).test {
            assertNull(awaitItem())

            val currentWeekStart = LocalDate.of(2026, 3, 22).minusDays(6)
            val baseWeeks = (1..4).map { weekOffset -> record(currentWeekStart.minusDays(7L * weekOffset)) }
            recordsFlow.value = baseWeeks + record(currentWeekStart.plusDays(1))

            assertEquals(HabitAlert.Inactivity(daysWithoutRecords = 5), awaitItem())
        }
    }
}
