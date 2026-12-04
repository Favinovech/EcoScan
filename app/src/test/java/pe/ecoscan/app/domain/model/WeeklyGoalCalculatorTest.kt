package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

private val LIMA = ZoneId.of("America/Lima")

private fun limaMillis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long =
    ZonedDateTime.of(year, month, day, hour, minute, 0, 0, LIMA).toInstant().toEpochMilli()

private fun record(weightKg: Double, recordedAt: Long) =
    WasteRecord(id = "r", category = WasteCategory.PLASTIC, weightKg = weightKg, points = 0, recordedAt = recordedAt)

class WeeklyGoalCalculatorTest {

    // 2026-01-05 es lunes; "ahora" es el jueves de esa semana.
    private val now = limaMillis(2026, 1, 8)

    @Test
    fun `sin ritmo la meta es la menor entre la meta del perfil y 2 kg`() {
        val goal = calculateWeeklyGoal(emptyList(), profileGoalKg = 5, paceKg = null, nowMillis = now)
        assertEquals(2.0, goal.goalKg, 0.001)

        val goalConMetaMenor = calculateWeeklyGoal(emptyList(), profileGoalKg = 1, paceKg = null, nowMillis = now)
        assertEquals(1.0, goalConMetaMenor.goalKg, 0.001)
    }

    @Test
    fun `con ritmo por debajo de la meta del perfil sube 15 por ciento como minimo medio kilo`() {
        // max(2,0 * 1,15 = 2,3; 2,0 + 0,5 = 2,5) = 2,5, ya múltiplo de 0,5.
        val goal = calculateWeeklyGoal(emptyList(), profileGoalKg = 5, paceKg = 2.0, nowMillis = now)
        assertEquals(2.5, goal.goalKg, 0.001)
    }

    @Test
    fun `la meta nunca pasa la meta del perfil`() {
        // max(2,9 * 1,15 = 3,335; 2,9 + 0,5 = 3,4) = 3,4, pero se limita a la meta del perfil (3).
        val goal = calculateWeeklyGoal(emptyList(), profileGoalKg = 3, paceKg = 2.9, nowMillis = now)
        assertEquals(3.0, goal.goalKg, 0.001)
        assertTrue(goal.goalKg <= goal.profileGoalKg.toDouble())
    }

    @Test
    fun `con ritmo igual o mayor que la meta del perfil la meta es la meta del perfil`() {
        val goal = calculateWeeklyGoal(emptyList(), profileGoalKg = 3, paceKg = 5.0, nowMillis = now)
        assertEquals(3.0, goal.goalKg, 0.001)
        assertTrue(goal.reachesProfileGoal)
    }

    @Test
    fun `la meta se redondea hacia arriba al siguiente multiplo de 0,5`() {
        // max(1,1 * 1,15 = 1,265; 1,1 + 0,5 = 1,6) = 1,6 -> redondea a 2,0.
        val goal = calculateWeeklyGoal(emptyList(), profileGoalKg = 10, paceKg = 1.1, nowMillis = now)
        assertEquals(2.0, goal.goalKg, 0.001)
    }

    @Test
    fun `el progreso solo cuenta lo reciclado desde el lunes 00h00`() {
        val records = listOf(
            record(weightKg = 10.0, recordedAt = limaMillis(2026, 1, 4, hour = 23, minute = 59)), // domingo anterior
            record(weightKg = 1.5, recordedAt = limaMillis(2026, 1, 5, hour = 0, minute = 0)), // lunes 00:00 de esta semana
            record(weightKg = 1.0, recordedAt = limaMillis(2026, 1, 6)) // martes de esta semana
        )
        val goal = calculateWeeklyGoal(records, profileGoalKg = 5, paceKg = null, nowMillis = now)
        assertEquals(2.5, goal.currentWeekKg, 0.001)
        assertEquals(2.5f / 2.0f, goal.progress, 0.001f)
    }
}
