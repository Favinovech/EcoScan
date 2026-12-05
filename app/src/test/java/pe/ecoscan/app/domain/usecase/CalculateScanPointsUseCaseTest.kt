package pe.ecoscan.app.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import pe.ecoscan.app.domain.model.WasteCategory

class CalculateScanPointsUseCaseTest {

    private val useCase = CalculateScanPointsUseCase()

    @Test
    fun `calcula puntos por kg segun la categoria`() {
        // Vidrio = 20 pts/kg x 2.5 kg = 50 pts
        assertEquals(50, useCase(WasteCategory.GLASS, 2.5))
    }

    @Test
    fun `los puntos nunca bajan de 1`() {
        assertEquals(1, useCase(WasteCategory.ORGANIC, 0.01))
    }
}
