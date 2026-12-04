package pe.ecoscan.app.data.remote.dto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardDtoTest {

    @Test
    fun `toDomain convierte todos los campos`() {
        val dto = RewardDto(
            id = "r1",
            title = "Entrada al zoológico",
            description = "Un boleto para el zoológico de Lima",
            cost = 150,
            active = false
        )

        val reward = dto.toDomain()

        assertEquals("r1", reward.id)
        assertEquals("Entrada al zoológico", reward.title)
        assertEquals("Un boleto para el zoológico de Lima", reward.description)
        assertEquals(150, reward.cost)
        assertEquals(false, reward.active)
    }

    @Test
    fun `active por defecto es true`() {
        val dto = RewardDto(id = "r1", title = "Título", description = "Desc", cost = 10)

        assertTrue(dto.toDomain().active)
    }
}
