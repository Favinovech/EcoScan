package pe.ecoscan.app.data.habit

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

// Programa el Worker diario de alertas de hábitos en cuanto hay sesión (HU13 criterio 5). A
// diferencia de ReminderCoordinator, no depende del perfil (el horario es fijo), así que basta
// con reaccionar al uid. Se inicia una sola vez desde EcoScanApplication, igual que
// ReminderCoordinator.
@Singleton
class HabitAlertCoordinator @Inject constructor(
    private val authRepository: AuthRepository,
    private val habitAlertScheduler: HabitAlertScheduler,
    dispatcherProvider: DispatcherProvider
) {

    private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.default)
    private var started = false

    fun start() {
        if (started) return
        started = true

        authRepository.currentUser
            .map { user -> user?.uid }
            .distinctUntilChanged()
            .filterNotNull()
            .onEach { habitAlertScheduler.schedule() }
            .launchIn(scope)
    }
}
