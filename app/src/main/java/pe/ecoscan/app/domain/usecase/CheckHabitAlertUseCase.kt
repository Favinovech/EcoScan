package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.first
import pe.ecoscan.app.domain.model.HabitAlertConstants
import pe.ecoscan.app.domain.notification.HabitAlertNotifier
import pe.ecoscan.app.domain.preferences.HabitAlertPreferences
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ProfileRepository
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

// Aplica la detección de hábitos (HU13 criterio 5) y decide si corresponde avisar: no avisa sin
// sesión, con el interruptor de notificaciones del perfil apagado, sin alerta detectada, ni si
// ya avisó en los últimos 3 días (la fecha del último aviso se guarda en DataStore, no en
// Room). Lo llama HabitAlertWorker una vez al día.
class CheckHabitAlertUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val getHabitAlertUseCase: GetHabitAlertUseCase,
    private val habitAlertPreferences: HabitAlertPreferences,
    private val habitAlertNotifier: HabitAlertNotifier
) {
    suspend operator fun invoke(nowMillis: Long = System.currentTimeMillis()) {
        val uid = authRepository.currentUser.first()?.uid ?: return
        val profile = profileRepository.observeProfile(uid).first() ?: return
        if (!profile.notificationsEnabled) return

        val alert = getHabitAlertUseCase(nowMillis).first() ?: return

        val lastAlertAtMillis = habitAlertPreferences.lastAlertAtMillis.first()
        if (lastAlertAtMillis != null) {
            val daysSinceLastAlert = daysBetween(lastAlertAtMillis, nowMillis, LIMA_ZONE)
            if (daysSinceLastAlert < HabitAlertConstants.MIN_DAYS_BETWEEN_ALERTS) return
        }

        habitAlertNotifier.notify(alert)
        habitAlertPreferences.setLastAlertAtMillis(nowMillis)
    }

    private companion object {
        val LIMA_ZONE: ZoneId = ZoneId.of("America/Lima")
    }
}

private fun daysBetween(fromMillis: Long, toMillis: Long, zone: ZoneId): Long {
    val from = Instant.ofEpochMilli(fromMillis).atZone(zone).toLocalDate()
    val to = Instant.ofEpochMilli(toMillis).atZone(zone).toLocalDate()
    return ChronoUnit.DAYS.between(from, to)
}
