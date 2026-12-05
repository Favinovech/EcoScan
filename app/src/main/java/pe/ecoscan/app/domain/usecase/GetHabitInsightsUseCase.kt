package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import pe.ecoscan.app.domain.model.HabitInsights
import pe.ecoscan.app.domain.model.UserProfile
import pe.ecoscan.app.domain.model.calculateMaterialPrediction
import pe.ecoscan.app.domain.model.calculateRecyclingPaceKg
import pe.ecoscan.app.domain.model.calculateWeeklyGoal
import pe.ecoscan.app.domain.repository.AuthRepository
import javax.inject.Inject

// Combina el perfil y el historial del usuario con sesión para armar las recomendaciones de
// la HU13 (parte 1: meta semanal y predicción de material). Emite null cuando el usuario
// todavía no tiene ningún registro: la pantalla muestra el estado vacío en vez de una meta
// con ceros sin sentido.
class GetHabitInsightsUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val observeUserProfileUseCase: ObserveUserProfileUseCase,
    private val getWasteRecordsUseCase: GetWasteRecordsUseCase
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(nowMillis: Long = System.currentTimeMillis()): Flow<HabitInsights?> =
        authRepository.currentUser
            .filterNotNull()
            .distinctUntilChanged()
            .flatMapLatest { user ->
                combine(
                    observeUserProfileUseCase(user.uid),
                    getWasteRecordsUseCase()
                ) { profile, records ->
                    if (records.isEmpty()) {
                        null
                    } else {
                        val profileGoalKg = profile?.weeklyGoalKg ?: UserProfile.DEFAULT_WEEKLY_GOAL_KG
                        val paceKg = calculateRecyclingPaceKg(records, nowMillis)
                        HabitInsights(
                            weeklyGoal = calculateWeeklyGoal(records, profileGoalKg, paceKg, nowMillis),
                            materialPrediction = calculateMaterialPrediction(records, paceKg, nowMillis)
                        )
                    }
                }
            }
}
