package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.domain.model.Reward
import pe.ecoscan.app.domain.repository.RewardRepository
import javax.inject.Inject

// Catálogo de recompensas, ordenado por costo ascendente (HU10 parte 3).
class GetRewardCatalogUseCase @Inject constructor(
    private val rewardRepository: RewardRepository
) {
    operator fun invoke(): Flow<List<Reward>> = rewardRepository.observeCatalog()
}
