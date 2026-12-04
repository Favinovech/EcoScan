package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import pe.ecoscan.app.domain.model.EcoPointsSummary
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.EcoPointsRepository
import javax.inject.Inject

// Saldo de EcoPuntos del usuario con sesión. Sin sesión, saldo vacío.
class GetEcoPointsSummaryUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val ecoPointsRepository: EcoPointsRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<EcoPointsSummary> =
        authRepository.currentUser
            .map { user -> user?.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid == null) flowOf(EcoPointsSummary(0, 0, 0)) else ecoPointsRepository.observeSummary(uid)
            }
}
