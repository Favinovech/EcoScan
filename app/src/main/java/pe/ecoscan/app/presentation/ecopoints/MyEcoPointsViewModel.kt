package pe.ecoscan.app.presentation.ecopoints

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pe.ecoscan.app.domain.usecase.GetEcoPointsProgressUseCase
import javax.inject.Inject

// Saldo, nivel e insignias del usuario con sesión (HU10 parte 2). La fuente (Room y el
// caché de Firestore) funciona sin conexión, así que la pantalla se actualiza sola apenas
// se guarda un escaneo nuevo.
@HiltViewModel
class MyEcoPointsViewModel @Inject constructor(
    getEcoPointsProgressUseCase: GetEcoPointsProgressUseCase
) : ViewModel() {

    val uiState: StateFlow<MyEcoPointsUiState> = getEcoPointsProgressUseCase()
        .map { progress ->
            MyEcoPointsUiState(
                isLoading = false,
                balance = progress.summary.balance,
                earnedPoints = progress.summary.scanPoints + progress.summary.reportPoints,
                redeemedPoints = progress.summary.redeemedPoints,
                levelProgress = progress.levelProgress,
                badges = progress.badges
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MyEcoPointsUiState()
        )
}
