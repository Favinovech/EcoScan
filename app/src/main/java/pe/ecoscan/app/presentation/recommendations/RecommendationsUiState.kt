package pe.ecoscan.app.presentation.recommendations

import pe.ecoscan.app.domain.model.HabitInsights

// insights null con isLoading false = estado vacío: el usuario todavía no tiene historial.
// recommendedPointState se carga aparte (ubicación y red), así que no bloquea lo anterior.
data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val insights: HabitInsights? = null,
    val recommendedPointState: RecommendedCollectionPointUiState = RecommendedCollectionPointUiState.Loading
)
