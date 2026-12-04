package pe.ecoscan.app.presentation.recommendations

import pe.ecoscan.app.domain.model.HabitInsights

// insights null con isLoading false = estado vacío: el usuario todavía no tiene historial.
data class RecommendationsUiState(
    val isLoading: Boolean = true,
    val insights: HabitInsights? = null
)
