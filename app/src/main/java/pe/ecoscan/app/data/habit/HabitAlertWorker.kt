package pe.ecoscan.app.data.habit

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import pe.ecoscan.app.domain.usecase.CheckHabitAlertUseCase

// Avisa cuando el usuario reduce su frecuencia de reciclaje o se vuelve inactivo (HU13
// criterio 5). Se encola como PeriodicWorkRequest una vez al día (HabitAlertScheduler calcula
// el retraso inicial hasta las 19:00 de America/Lima).
//
// WorkManager no garantiza la hora exacta de ejecución: Doze y el ahorro de batería pueden
// retrasarla, igual que con ReminderWorker.
@HiltWorker
class HabitAlertWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val checkHabitAlertUseCase: CheckHabitAlertUseCase
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        checkHabitAlertUseCase()
        return Result.success()
    }
}
