package pe.ecoscan.app.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pe.ecoscan.app.domain.usecase.GetHabitInsightsUseCase
import javax.inject.Inject

// Pantalla «Recomendaciones» (HU13 parte 1): meta semanal ajustada al ritmo del usuario y
// predicción del material que más desecha. La fuente es Room, así que funciona sin conexión.
@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    getHabitInsightsUseCase: GetHabitInsightsUseCase
) : ViewModel() {

    val uiState: StateFlow<RecommendationsUiState> = getHabitInsightsUseCase()
        .map { insights -> RecommendationsUiState(isLoading = false, insights = insights) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RecommendationsUiState()
        )
}
