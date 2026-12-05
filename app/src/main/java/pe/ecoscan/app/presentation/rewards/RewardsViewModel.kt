package pe.ecoscan.app.presentation.rewards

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.usecase.ClaimReportPointsUseCase
import pe.ecoscan.app.domain.usecase.GetEcoPointsSummaryUseCase
import pe.ecoscan.app.domain.usecase.GetMyRedemptionsUseCase
import pe.ecoscan.app.domain.usecase.GetRewardCatalogUseCase
import pe.ecoscan.app.domain.usecase.RedeemRewardResult
import pe.ecoscan.app.domain.usecase.RedeemRewardUseCase
import javax.inject.Inject

// Pantalla «Recompensas» (HU10 parte 3): catálogo ordenado por costo, saldo, confirmación
// de canje y «Mis canjes». El catálogo y los canjes llegan combinados en un solo Flow; el
// diálogo de confirmación y el canje en curso son estado propio de la pantalla. Al abrirse,
// cobra los reportes confirmados pendientes (HU10 parte 4) y avisa cuántos EcoPuntos nuevos
// se ganaron, si corresponde.
@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val getEcoPointsSummaryUseCase: GetEcoPointsSummaryUseCase,
    private val getRewardCatalogUseCase: GetRewardCatalogUseCase,
    private val getMyRedemptionsUseCase: GetMyRedemptionsUseCase,
    private val redeemRewardUseCase: RedeemRewardUseCase,
    private val claimReportPointsUseCase: ClaimReportPointsUseCase,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(RewardsUiState())
    val uiState: StateFlow<RewardsUiState> = _uiState.asStateFlow()

    init {
        observeCatalogAndRedemptions()
        claimReportPoints()
    }

    private fun claimReportPoints() {
        viewModelScope.launch(dispatcherProvider.main) {
            val claimedPoints = claimReportPointsUseCase()
            if (claimedPoints > 0) {
                _uiState.update {
                    it.copy(pointsClaimedMessage = "Ganaste $claimedPoints EcoPuntos por reportes confirmados")
                }
            }
        }
    }

    private fun observeCatalogAndRedemptions() {
        combine(
            getEcoPointsSummaryUseCase(),
            getRewardCatalogUseCase(),
            getMyRedemptionsUseCase()
        ) { summary, rewards, redemptions ->
            val balance = summary.balance
            val catalog = rewards
                .filter { it.active }
                .map { reward ->
                    RewardOption(
                        reward = reward,
                        canAfford = balance >= reward.cost,
                        missingPoints = (reward.cost - balance).coerceAtLeast(0)
                    )
                }
            val redemptionItems = redemptions.map { transaction ->
                RedemptionItem(
                    transaction = transaction,
                    rewardTitle = rewards.firstOrNull { it.id == transaction.sourceId }?.title.orEmpty()
                )
            }
            Triple(balance, catalog, redemptionItems)
        }
            .onEach { (balance, catalog, redemptionItems) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        balance = balance,
                        catalog = catalog,
                        redemptions = redemptionItems
                    )
                }
            }
            .flowOn(dispatcherProvider.io)
            .launchIn(viewModelScope)
    }

    fun onRedeemRequested(reward: Reward) {
        _uiState.update { it.copy(pendingConfirmation = reward) }
    }

    fun onRedeemDismissed() {
        if (_uiState.value.isRedeeming) return
        _uiState.update { it.copy(pendingConfirmation = null) }
    }

    fun onRedeemConfirmed() {
        val state = _uiState.value
        val reward = state.pendingConfirmation ?: return
        if (state.isRedeeming) return

        viewModelScope.launch(dispatcherProvider.main) {
            _uiState.update { it.copy(isRedeeming = true, errorReason = null) }
            when (val result = redeemRewardUseCase(reward)) {
                is RedeemRewardResult.Success -> _uiState.update {
                    it.copy(
                        isRedeeming = false,
                        pendingConfirmation = null,
                        openQrForTransactionId = result.transaction.id
                    )
                }
                RedeemRewardResult.InsufficientBalance -> onRedeemFailed(RewardsErrorReason.INSUFFICIENT_BALANCE)
                RedeemRewardResult.NoConnection -> onRedeemFailed(RewardsErrorReason.NO_CONNECTION)
                RedeemRewardResult.NoSession -> onRedeemFailed(RewardsErrorReason.NO_SESSION)
                RedeemRewardResult.RewardUnavailable -> onRedeemFailed(RewardsErrorReason.REWARD_UNAVAILABLE)
                RedeemRewardResult.Error -> onRedeemFailed(RewardsErrorReason.UNKNOWN)
            }
        }
    }

    private fun onRedeemFailed(reason: RewardsErrorReason) {
        _uiState.update { it.copy(isRedeeming = false, pendingConfirmation = null, errorReason = reason) }
    }

    fun onQrOpened() {
        _uiState.update { it.copy(openQrForTransactionId = null) }
    }

    fun onErrorShown() {
        _uiState.update { it.copy(errorReason = null) }
    }

    fun onPointsClaimedMessageShown() {
        _uiState.update { it.copy(pointsClaimedMessage = null) }
    }
}
