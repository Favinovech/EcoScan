package pe.ecoscan.app.presentation.recommendations

import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.RecommendedAction

// insights null con isLoading false = estado vacío: el usuario todavía no tiene historial.
// recommendedPointState se carga aparte (ubicación y red), así que no bloquea lo anterior.
// recommendedActions se recalcula cada vez que cambia el punto recomendado (HU13 criterio 1).
// habitAlert es la misma detección que dispara el aviso push (HU13 criterio 5), sin el límite
// de 3 días: se muestra siempre que haya caída o inactividad.
data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val insights: HabitInsights? = null,
    val recommendedPointState: RecommendedCollectionPointUiState = RecommendedCollectionPointUiState.Loading,
    val recommendedActions: List<RecommendedAction> = emptyList(),
    val habitAlert: HabitAlert? = null
)
