package pe.ecoscan.app.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.ecoscan.app.domain.usecase.GetHabitInsightsUseCase
import pe.ecoscan.app.domain.usecase.GetRecommendedCollectionPointUseCase
import javax.inject.Inject

// Pantalla «Recomendaciones» (HU13): meta semanal ajustada al ritmo del usuario,
// predicción del material que más desecha (parte 1, la fuente es Room, así que funciona
// sin conexión) y el punto de acopio más conveniente por horario y cercanía (parte 2, con
// ubicación y red: se carga aparte para no frenar lo anterior).
@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    getHabitInsightsUseCase: GetHabitInsightsUseCase,
    private val getRecommendedCollectionPointUseCase: GetRecommendedCollectionPointUseCase
) : ViewModel() {

    private val insightsFlow = getHabitInsightsUseCase()
    private val recommendedPointState =
        MutableStateFlow<RecommendedCollectionPointUiState>(RecommendedCollectionPointUiState.Loading)

    val uiState: StateFlow<RecommendationsUiState> = combine(
        insightsFlow,
        recommendedPointState
    ) { insights, pointState ->
        RecommendationsUiState(isLoading = false, insights = insights, recommendedPointState = pointState)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecommendationsUiState()
    )

    init {
        loadRecommendedPoint()
    }

    // Se llama al abrir la pantalla y cada vez que el usuario reintenta (tras dar el
    // permiso de ubicación o tocar «Reintentar»).
    fun loadRecommendedPoint() {
        recommendedPointState.value = RecommendedCollectionPointUiState.Loading
        viewModelScope.launch {
            val predictedMaterial = insightsFlow.first()?.materialPrediction?.category
            recommendedPointState.value = RecommendedCollectionPointUiState.Loaded(
                getRecommendedCollectionPointUseCase(predictedMaterial)
            )
        }
    }
}
