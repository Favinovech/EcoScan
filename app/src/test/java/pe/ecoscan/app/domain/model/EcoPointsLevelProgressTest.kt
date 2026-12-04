package pe.ecoscan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EcoPointsLevelProgressTest {

    @Test
    fun `0 y 99 puntos dan el nivel Semilla`() {
        assertEquals(EcoPointsLevel.SEED, EcoPointsLevelProgress.calculate(0).currentLevel)
        assertEquals(EcoPointsLevel.SEED, EcoPointsLevelProgress.calculate(99).currentLevel)
    }

    @Test
    fun `100 puntos dan el nivel Brote`() {
        assertEquals(EcoPointsLevel.SPROUT, EcoPointsLevelProgress.calculate(100).currentLevel)
    }

    @Test
    fun `1500 puntos o mas dan el nivel Bosque con progreso 1 y sin siguiente nivel`() {
        val progress = EcoPointsLevelProgress.calculate(1500)
        assertEquals(EcoPointsLevel.FOREST, progress.currentLevel)
        assertNull(progress.nextLevel)
        assertEquals(1f, progress.progress)
        assertEquals(0, progress.pointsToNextLevel)

        val wayAbove = EcoPointsLevelProgress.calculate(5000)
        assertEquals(EcoPointsLevel.FOREST, wayAbove.currentLevel)
        assertEquals(1f, wayAbove.progress)
    }

    @Test
    fun `los puntos que faltan son correctos en cada tramo`() {
        val seed = EcoPointsLevelProgress.calculate(40)
        assertEquals(EcoPointsLevel.SEED, seed.currentLevel)
        assertEquals(EcoPointsLevel.SPROUT, seed.nextLevel)
        assertEquals(60, seed.pointsToNextLevel)
        assertEquals(0.4f, seed.progress)

        val sprout = EcoPointsLevelProgress.calculate(150)
        assertEquals(EcoPointsLevel.SPROUT, sprout.currentLevel)
        assertEquals(EcoPointsLevel.BUSH, sprout.nextLevel)
        assertEquals(150, sprout.pointsToNextLevel)

        val bush = EcoPointsLevelProgress.calculate(700)
        assertEquals(EcoPointsLevel.TREE, bush.currentLevel)
        assertEquals(EcoPointsLevel.FOREST, bush.nextLevel)
        assertEquals(800, bush.pointsToNextLevel)
    }
}
