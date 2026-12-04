package pe.ecoscan.app.presentation.recommendations

import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.RecommendedAction

// insights null con isLoading false = estado vacío: el usuario todavía no tiene historial.
// recommendedPointState se carga aparte (ubicación y red), así que no bloquea lo anterior.
// recommendedActions se recalcula cada vez que cambia el punto recomendado (HU13 criterio 1).
data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val insights: HabitInsights? = null,
    val recommendedPointState: RecommendedCollectionPointUiState = RecommendedCollectionPointUiState.Loading,
    val recommendedActions: List<RecommendedAction> = emptyList()
)
