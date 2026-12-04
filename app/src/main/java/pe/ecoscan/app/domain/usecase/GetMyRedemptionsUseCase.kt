package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import pe.ecoscan.app.domain.model.PointTransaction
import pe.ecoscan.app.domain.model.PointTransactionType
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import javax.inject.Inject

// "Mis canjes" (HU10 parte 3): los REDEMPTION del usuario con sesión, del más reciente al
// más antiguo. Sin sesión, lista vacía.
class GetMyRedemptionsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val ecoPointsRepository: EcoPointsRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<PointTransaction>> =
        authRepository.currentUser
            .map { user -> user?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid == null) {
                    flowOf(emptyList())
                } else {
                    ecoPointsRepository.observeTransactions(uid).map { transactions ->
                        transactions
                            .filter { it.type == PointTransactionType.REDEMPTION }
                            .sortedByDescending { it.recordedAt }
                    }
                }
            }
}
