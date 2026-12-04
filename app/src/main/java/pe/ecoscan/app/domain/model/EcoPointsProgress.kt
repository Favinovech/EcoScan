package pe.ecoscan.app.domain.model

// Estado completo de "Mis EcoPuntos" (HU10 parte 2): saldo, nivel (según puntos ganados) e
// insignias, listo para que la presentación lo pinte sin recalcular nada.
data class EcoPointsProgress(
    val summary: EcoPointsSummary,
    val levelProgress: EcoPointsLevelProgress,
    val badges: List<Badge>
)
