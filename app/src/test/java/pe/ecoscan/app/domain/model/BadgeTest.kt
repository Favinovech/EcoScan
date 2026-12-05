package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun record(
    id: String,
    category: WasteCategory,
    weightKg: Double = 1.0,
    recordedAt: Long = 0L
) = WasteRecord(id = id, category = category, weightKg = weightKg, points = 10, recordedAt = recordedAt)

class BadgeTest {

    @Test
    fun `sin datos todas las insignias quedan bloqueadas con progreso cero`() {
        val badges = Badge.calculateAll(records = emptyList(), reportPoints = 0)

        assertEquals(BadgeId.entries.size, badges.size)
        badges.forEach { badge ->
            assertFalse(badge.id.name, badge.unlocked)
            assertEquals(badge.id.name, 0, badge.progress)
        }
    }

    @Test
    fun `Primer paso se desbloquea con un registro`() {
        val badges = Badge.calculateAll(listOf(record("1", WasteCategory.PLASTIC)), reportPoints = 0)
        val firstStep = badges.first { it.id == BadgeId.FIRST_STEP }
        assertTrue(firstStep.unlocked)
        assertEquals(1, firstStep.progress)
    }

    @Test
    fun `Constante se desbloquea justo con 10 registros`() {
        val nineRecords = (1..9).map { record(it.toString(), WasteCategory.GLASS) }
        val nine = Badge.calculateAll(nineRecords, reportPoints = 0).first { it.id == BadgeId.CONSISTENT }
        assertFalse(nine.unlocked)
        assertEquals(9, nine.progress)

        val tenRecords = (1..10).map { record(it.toString(), WasteCategory.GLASS) }
        val ten = Badge.calculateAll(tenRecords, reportPoints = 0).first { it.id == BadgeId.CONSISTENT }
        assertTrue(ten.unlocked)
        assertEquals(10, ten.progress)
    }

    @Test
    fun `las insignias por categoria cuentan solo su categoria`() {
        val records = listOf(
            record("1", WasteCategory.PLASTIC),
            record("2", WasteCategory.PLASTIC),
            record("3", WasteCategory.GLASS)
        )
        val badges = Badge.calculateAll(records, reportPoints = 0)

        assertEquals(2, badges.first { it.id == BadgeId.PLASTIC_FRIEND }.progress)
        assertEquals(1, badges.first { it.id == BadgeId.GLASS_SAFE }.progress)
        assertEquals(0, badges.first { it.id == BadgeId.PAPER_CARDBOARD }.progress)
    }

    @Test
    fun `Manejo responsable se desbloquea con un solo registro peligroso`() {
        val badges = Badge.calculateAll(listOf(record("1", WasteCategory.HAZARDOUS)), reportPoints = 0)
        val badge = badges.first { it.id == BadgeId.RESPONSIBLE_HANDLING }
        assertTrue(badge.unlocked)
        assertEquals(1, badge.progress)
    }

    @Test
    fun `10 kilos suma el peso de todos los registros sin importar la categoria`() {
        val records = listOf(
            record("1", WasteCategory.PLASTIC, weightKg = 4.0),
            record("2", WasteCategory.ORGANIC, weightKg = 5.9)
        )
        val notYet = Badge.calculateAll(records, reportPoints = 0).first { it.id == BadgeId.TEN_KILOS }
        assertFalse(notYet.unlocked)
        assertEquals(9, notYet.progress)

        val completed = records + record("3", WasteCategory.METAL, weightKg = 0.2)
        val badge = Badge.calculateAll(completed, reportPoints = 0).first { it.id == BadgeId.TEN_KILOS }
        assertTrue(badge.unlocked)
        assertEquals(10, badge.progress)
    }

    @Test
    fun `Semana verde usa la racha mas larga sobre 7`() {
        val millisPerDay = 24L * 60 * 60 * 1000
        val base = 1_700_000_000_000L
        val records = (0 until 7).map { day -> record(day.toString(), WasteCategory.PAPER, recordedAt = base + day * millisPerDay) }
        val badge = Badge.calculateAll(records, reportPoints = 0).first { it.id == BadgeId.GREEN_WEEK }
        assertTrue(badge.unlocked)
        assertEquals(7, badge.progress)
    }

    @Test
    fun `Reportero se desbloquea cuando reportPoints es mayor que cero`() {
        val locked = Badge.calculateAll(emptyList(), reportPoints = 0).first { it.id == BadgeId.REPORTER }
        assertFalse(locked.unlocked)

        val unlocked = Badge.calculateAll(emptyList(), reportPoints = 40).first { it.id == BadgeId.REPORTER }
        assertTrue(unlocked.unlocked)
        assertEquals(1, unlocked.progress)
    }
}
