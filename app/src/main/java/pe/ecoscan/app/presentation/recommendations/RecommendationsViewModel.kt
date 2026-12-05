package pe.ecoscan.app.presentation.recommendations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.ecoscan.app.domain.usecase.GetHabitAlertUseCase
import pe.ecoscan.app.domain.usecase.GetHabitInsightsUseCase
import pe.ecoscan.app.domain.usecase.GetRecommendedActionsUseCase
import pe.ecoscan.app.domain.usecase.GetRecommendedCollectionPointUseCase
import javax.inject.Inject

// Pantalla «Recomendaciones» (HU13): meta semanal ajustada al ritmo del usuario,
// predicción del material que más desecha (parte 1, la fuente es Room, así que funciona
// sin conexión), el punto de acopio más conveniente por horario y cercanía (parte 2, con
// ubicación y red: se carga aparte para no frenar lo anterior), las acciones sugeridas por
// el motor de recomendaciones (parte 3, criterio 1) y la alerta de hábitos (parte 4,
// criterio 5/6, sin el límite de 3 días que sí aplica al aviso push).
@HiltViewModel
class RecommendationsViewModel @Inject constructor(
    getHabitInsightsUseCase: GetHabitInsightsUseCase,
    private val getRecommendedCollectionPointUseCase: GetRecommendedCollectionPointUseCase,
    getRecommendedActionsUseCase: GetRecommendedActionsUseCase,
    getHabitAlertUseCase: GetHabitAlertUseCase
) : ViewModel() {

    private val insightsFlow = getHabitInsightsUseCase()
    private val habitAlertFlow = getHabitAlertUseCase()
    private val recommendedPointState =
        MutableStateFlow<RecommendedCollectionPointUiState>(RecommendedCollectionPointUiState.Loading)

    // Se recalcula cada vez que recommendedPointState cambia (de Loading a Loaded, o al
    // reintentar), además de cada vez que cambian la meta, el nivel, las insignias o el
    // historial.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val recommendedActionsFlow = recommendedPointState.flatMapLatest { pointState ->
        val collectionPointResult = (pointState as? RecommendedCollectionPointUiState.Loaded)?.result
        getRecommendedActionsUseCase(collectionPointResult)
    }

    val uiState: StateFlow<RecommendationsUiState> = combine(
        insightsFlow,
        recommendedPointState,
        recommendedActionsFlow,
        habitAlertFlow
    ) { insights, pointState, recommendedActions, habitAlert ->
        RecommendationsUiState(
            isLoading = false,
            insights = insights,
            recommendedPointState = pointState,
            recommendedActions = recommendedActions,
            habitAlert = habitAlert
        )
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
