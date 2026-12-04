package pe.ecoscan.app.domain.model

// Niveles de gamificación (HU10 parte 2), ordenados por puntos mínimos ascendentes.
// El nivel se calcula con los puntos GANADOS (scanPoints + reportPoints), nunca con el
// saldo: canjear recompensas no debe hacer bajar de nivel.
enum class EcoPointsLevel(val minPoints: Int) {
    SEED(0),
    SPROUT(100),
    BUSH(300),
    TREE(700),
    FOREST(1500);

    companion object {
        fun forEarnedPoints(earnedPoints: Int): EcoPointsLevel =
            entries.last { earnedPoints >= it.minPoints }
    }
}

// Progreso del usuario dentro de su nivel actual: el nivel siguiente (null en el último),
// el avance entre 0 y 1, y los puntos que faltan para subir (0 en el último nivel).
data class EcoPointsLevelProgress(
    val currentLevel: EcoPointsLevel,
    val nextLevel: EcoPointsLevel?,
    val progress: Float,
    val pointsToNextLevel: Int
) {
    companion object {
        // Función pura: solo depende de los puntos ganados, no del saldo disponible.
        fun calculate(earnedPoints: Int): EcoPointsLevelProgress {
            val levels = EcoPointsLevel.entries
            val currentLevel = EcoPointsLevel.forEarnedPoints(earnedPoints)
            val nextLevel = levels.getOrNull(levels.indexOf(currentLevel) + 1)

            if (nextLevel == null) {
                return EcoPointsLevelProgress(currentLevel, null, progress = 1f, pointsToNextLevel = 0)
            }

            val levelSpan = nextLevel.minPoints - currentLevel.minPoints
            val advanced = earnedPoints - currentLevel.minPoints
            val progress = (advanced.toFloat() / levelSpan).coerceIn(0f, 1f)
            return EcoPointsLevelProgress(
                currentLevel = currentLevel,
                nextLevel = nextLevel,
                progress = progress,
                pointsToNextLevel = nextLevel.minPoints - earnedPoints
            )
        }
    }
}
