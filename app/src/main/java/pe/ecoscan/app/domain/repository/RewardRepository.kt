package pe.ecoscan.app.domain.repository

import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.domain.model.Reward

// Catálogo de recompensas (rewards/{rewardId}), de solo lectura, ordenado por costo
// ascendente. Incluye recompensas inactivas: la presentación decide si las muestra en el
// catálogo canjeable o solo las usa para mostrar el nombre de un canje pasado.
interface RewardRepository {
    fun observeCatalog(): Flow<List<Reward>>
}
