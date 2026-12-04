package pe.ecoscan.app.presentation.redemption

data class RedemptionQrUiState(
    val isLoading: Boolean = true,
    val found: Boolean = false,
    val rewardTitle: String = "",
    val redemptionCode: String = "",
    val recordedAt: Long = 0L
)
