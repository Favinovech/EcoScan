package pe.ecoscan.app.presentation.redemption

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.usecase.GetMyRedemptionsUseCase
import pe.ecoscan.app.domain.usecase.GetRewardCatalogUseCase
import javax.inject.Inject

// Pantalla del QR de un canje (HU10 parte 3): busca la transacción por id entre "mis
// canjes" y junta el nombre de la recompensa desde el catálogo. Si el canje no existe
// (id inválido o ya no es del usuario), found queda en false.
@HiltViewModel
class RedemptionQrViewModel @Inject constructor(
    private val getMyRedemptionsUseCase: GetMyRedemptionsUseCase,
    private val getRewardCatalogUseCase: GetRewardCatalogUseCase,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(RedemptionQrUiState())
    val uiState: StateFlow<RedemptionQrUiState> = _uiState.asStateFlow()

    private var loadedTransactionId: String? = null

    fun load(transactionId: String) {
        if (loadedTransactionId == transactionId) return
        loadedTransactionId = transactionId

        combine(getMyRedemptionsUseCase(), getRewardCatalogUseCase()) { redemptions, rewards ->
            val transaction = redemptions.firstOrNull { it.id == transactionId }
            if (transaction == null) {
                RedemptionQrUiState(isLoading = false, found = false)
            } else {
                RedemptionQrUiState(
                    isLoading = false,
                    found = true,
                    rewardTitle = rewards.firstOrNull { it.id == transaction.sourceId }?.title.orEmpty(),
                    redemptionCode = transaction.redemptionCode.orEmpty(),
                    recordedAt = transaction.recordedAt
                )
            }
        }
            .onEach { state -> _uiState.value = state }
            .flowOn(dispatcherProvider.io)
            .launchIn(viewModelScope)
    }
}
