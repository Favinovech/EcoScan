package pe.ecoscan.app.presentation.ecopoints

import pe.ecoscan.app.domain.model.Badge
import pe.ecoscan.app.domain.model.EcoPointsLevelProgress

data class MyEcoPointsUiState(
    val isLoading: Boolean = true,
    val balance: Int = 0,
    val earnedPoints: Int = 0,
    val redeemedPoints: Int = 0,
    val levelProgress: EcoPointsLevelProgress? = null,
    val badges: List<Badge> = emptyList(),
    // Mensaje de una sola vez (Snackbar): se llena cuando ClaimReportPointsUseCase cobró
    // puntos de reportes confirmados al abrir la pantalla.
    val userMessage: String? = null
)
