package pe.ecoscan.app.data.habit

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import pe.ecoscan.app.domain.model.HabitAlertConstants
import pe.ecoscan.app.domain.schedule.calculateInitialDelayUntilDailyTimeMillis
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val PERIODIC_WORK_NAME = "habit_alert_periodic_work"
private const val PERIOD_DAYS = 1L

// Encola el Worker diario de alertas de hábitos (HU13 criterio 5). A diferencia de
// ReminderScheduler, el horario no depende del perfil (siempre es a las 19:00 de
// America/Lima), así que ExistingPeriodicWorkPolicy.KEEP evita reiniciar la cuenta cada vez
// que arranca la app con sesión.
@Singleton
class HabitAlertScheduler @Inject constructor(
    private val workManager: WorkManager
) {

    fun schedule() {
        val initialDelayMillis = calculateInitialDelayUntilDailyTimeMillis(
            hour = HabitAlertConstants.DAILY_ALERT_HOUR_LIMA,
            nowMillis = System.currentTimeMillis()
        )

        val request = PeriodicWorkRequestBuilder<HabitAlertWorker>(PERIOD_DAYS, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
