package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.first
import pe.ecoscan.app.core.network.ConnectivityObserver
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.RedemptionCodeGenerator
import pe.ecoscan.app.domain.model.RedemptionOutcome
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import javax.inject.Inject
import kotlin.random.Random

// Resultado de intentar canjear una recompensa.
sealed interface RedeemRewardResult {
    data class Success(val transaction: PointTransaction) : RedeemRewardResult
    data object InsufficientBalance : RedeemRewardResult
    data object NoConnection : RedeemRewardResult
    data object NoSession : RedeemRewardResult
    data object RewardUnavailable : RedeemRewardResult
    data object Error : RedeemRewardResult
}

// Orquesta el canje de una recompensa (HU10 parte 3): exige sesión, saldo suficiente e
// internet antes de intentar la transacción de Firestore. Si alguna de esas comprobaciones
// falla, no se escribe nada; la transacción vuelve a comprobar que la recompensa siga
// activa y con el mismo costo que vio el usuario.
class RedeemRewardUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val ecoPointsRepository: EcoPointsRepository,
    private val connectivityObserver: ConnectivityObserver
) {
    suspend operator fun invoke(reward: Reward, random: Random = Random): RedeemRewardResult {
        val uid = authRepository.currentUser.first()?.uid ?: return RedeemRewardResult.NoSession

        if (!connectivityObserver.isOnline.first()) return RedeemRewardResult.NoConnection

        val balance = ecoPointsRepository.observeSummary(uid).first().balance
        if (balance < reward.cost) return RedeemRewardResult.InsufficientBalance

        val redemptionCode = RedemptionCodeGenerator.generate(random)
        val outcome = ecoPointsRepository.redeem(uid, reward, redemptionCode).getOrElse {
            return RedeemRewardResult.Error
        }
        return when (outcome) {
            is RedemptionOutcome.Success -> RedeemRewardResult.Success(outcome.transaction)
            RedemptionOutcome.RewardUnavailable -> RedeemRewardResult.RewardUnavailable
        }
    }
}
