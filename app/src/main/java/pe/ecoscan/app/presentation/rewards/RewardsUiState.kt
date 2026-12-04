package pe.ecoscan.app.presentation.rewards

import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.Reward

// Por qué no se pudo completar un canje; la pantalla traduce cada valor a un mensaje de
// strings.xml.
enum class RewardsErrorReason {
    INSUFFICIENT_BALANCE,
    NO_CONNECTION,
    NO_SESSION,
    REWARD_UNAVAILABLE,
    UNKNOWN
}

data class RewardsUiState(
    val isLoading: Boolean = true,
    val balance: Int = 0,
    val catalog: List<RewardOption> = emptyList(),
    val redemptions: List<RedemptionItem> = emptyList(),
    val pendingConfirmation: Reward? = null,
    val isRedeeming: Boolean = false,
    val errorReason: RewardsErrorReason? = null,
    // Evento de una sola vez: id de la transacción cuyo QR hay que abrir apenas se canjea.
    val openQrForTransactionId: String? = null,
    // Mensaje de una sola vez (Snackbar): se llena cuando ClaimReportPointsUseCase cobró
    // puntos de reportes confirmados al abrir la pantalla.
    val pointsClaimedMessage: String? = null
)

data class RewardOption(
    val reward: Reward,
    val canAfford: Boolean,
    val missingPoints: Int
)

data class RedemptionItem(
    val transaction: PointTransaction,
    val rewardTitle: String
)
