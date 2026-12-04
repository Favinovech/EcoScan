package pe.ecoscan.app.data.notification

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import pe.ecoscan.app.R
import pe.ecoscan.app.domain.model.HabitAlert
import pe.ecoscan.app.domain.notification.HabitAlertNotifier
import pe.ecoscan.app.domain.notification.selectHabitAlertChannelId
import java.util.Locale
import javax.inject.Inject

private const val HABIT_ALERT_NOTIFICATION_ID = 1003
private const val RECOMMENDATIONS_ROUTE = "recommendations"

// Implementación real de HabitAlertNotifier (HU13 criterio 5): delega en NotificationPoster,
// que respeta el interruptor maestro del perfil y las preferencias de sonido/vibración, pero
// con el canal propio "Hábitos de reciclaje" (selectHabitAlertChannelId) y abriendo
// «Recomendaciones» al tocarla.
class VisualHabitAlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notificationPoster: NotificationPoster
) : HabitAlertNotifier {

    override suspend fun notify(alert: HabitAlert) {
        val (title, body) = when (alert) {
            is HabitAlert.FrequencyDrop -> context.getString(R.string.notification_habit_drop_title) to
                context.getString(
                    R.string.notification_habit_drop_body,
                    alert.daysWithRecordsLast7,
                    formatDays(alert.baseDaysPerWeek)
                )

            is HabitAlert.Inactivity -> context.getString(
                R.string.notification_habit_inactivity_title,
                alert.daysWithoutRecords
            ) to context.getString(R.string.notification_habit_inactivity_body)
        }
        notificationPoster.post(
            notificationId = HABIT_ALERT_NOTIFICATION_ID,
            title = title,
            body = body,
            destinationRoute = RECOMMENDATIONS_ROUTE,
            channelIdSelector = ::selectHabitAlertChannelId
        )
    }

    private fun formatDays(value: Double): String = String.format(Locale.US, "%.1f", value)
}
