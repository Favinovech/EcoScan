package pe.ecoscan.app.presentation.ecopoints

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.ecoscan.app.domain.usecase.ClaimReportPointsUseCase
import pe.ecoscan.app.domain.usecase.GetEcoPointsProgressUseCase
import javax.inject.Inject

// Saldo, nivel e insignias del usuario con sesión (HU10 parte 2). La fuente (Room y el
// caché de Firestore) funciona sin conexión, así que la pantalla se actualiza sola apenas
// se guarda un escaneo nuevo. Al abrirse, cobra los reportes confirmados pendientes
// (HU10 parte 4) y avisa cuántos EcoPuntos nuevos se ganaron, si corresponde.
@HiltViewModel
class MyEcoPointsViewModel @Inject constructor(
    getEcoPointsProgressUseCase: GetEcoPointsProgressUseCase,
    private val claimReportPointsUseCase: ClaimReportPointsUseCase
) : ViewModel() {

    private val claimedPointsMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MyEcoPointsUiState> = combine(
        getEcoPointsProgressUseCase(),
        claimedPointsMessage
    ) { progress, message ->
        MyEcoPointsUiState(
            isLoading = false,
            balance = progress.summary.balance,
            earnedPoints = progress.summary.scanPoints + progress.summary.reportPoints,
            redeemedPoints = progress.summary.redeemedPoints,
            levelProgress = progress.levelProgress,
            badges = progress.badges,
            userMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MyEcoPointsUiState()
    )

    init {
        viewModelScope.launch {
            val claimedPoints = claimReportPointsUseCase()
            if (claimedPoints > 0) {
                claimedPointsMessage.value = "Ganaste $claimedPoints EcoPuntos por reportes confirmados"
            }
        }
    }

    fun clearUserMessage() {
        claimedPointsMessage.value = null
    }
}
