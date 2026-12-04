package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.model.detectHabitAlert
import pe.ecoscan.app.domain.repository.AuthRepository
import javax.inject.Inject

// Detección de hábitos (HU13 criterio 5) para el usuario con sesión, recalculada cada vez que
// cambia su historial. No aplica el interruptor de notificaciones ni el límite de 3 días entre
// avisos: esos son solo para el aviso push (ver CheckHabitAlertUseCase). Lo usa
// RecommendationsViewModel para mostrar la misma alerta en pantalla (criterio 6).
class GetHabitAlertUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val getWasteRecordsUseCase: GetWasteRecordsUseCase
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(nowMillis: Long = System.currentTimeMillis()): Flow<HabitAlert?> =
        authRepository.currentUser
            .filterNotNull()
            .distinctUntilChanged()
            .flatMapLatest {
                getWasteRecordsUseCase().map { records -> detectHabitAlert(records, nowMillis) }
            }
}
