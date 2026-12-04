package pe.ecoscan.app.data.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import pe.ecoscan.app.MainActivity
import pe.ecoscan.app.R
import pe.ecoscan.app.domain.notification.selectNotificationChannelId
import pe.ecoscan.app.domain.preferences.NotificationPreferences
import pe.ecoscan.app.domain.repository.AuthRepository
import pe.ecoscan.app.domain.repository.ProfileRepository
import javax.inject.Inject
import javax.inject.Singleton

// Punto único donde EcoScan muestra notificaciones visuales (recordatorios de la parte 1 y
// mensajes de FCM de la parte 2). Centraliza aquí el interruptor maestro del perfil, el canal
// según sonido/vibración, y el chequeo del permiso POST_NOTIFICATIONS, para que ningún llamador
// tenga que repetir esa lógica.
@Singleton
class NotificationPoster @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val notificationPreferences: NotificationPreferences
) {

    // destinationRoute (HU13 criterio 5): si viene, tocar la notificación abre la app en esa
    // ruta de EcoScanNavHost (ver MainActivity y EcoScanApp). channelIdSelector permite que
    // otros avisos (como HabitAlertNotifier) usen un canal distinto al de los recordatorios,
    // sin dejar de respetar las preferencias de sonido/vibración de la HU09.
    suspend fun post(
        notificationId: Int,
        title: String,
        body: String,
        destinationRoute: String? = null,
        channelIdSelector: (soundEnabled: Boolean, vibrationEnabled: Boolean) -> String = ::selectNotificationChannelId
    ) {
        if (title.isBlank() && body.isBlank()) return
        if (!hasNotificationPermission()) return

        val uid = authRepository.currentUser.first()?.uid ?: return
        val profile = profileRepository.observeProfile(uid).first() ?: return
        if (!profile.notificationsEnabled) return

        val channelId = channelIdSelector(
            notificationPreferences.soundEnabled.first(),
            notificationPreferences.vibrationEnabled.first()
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
        if (destinationRoute != null) {
            builder.setContentIntent(buildContentIntent(notificationId, destinationRoute))
        }
        val notification = builder.build()

        // Chequeo explícito junto a la llamada para que Lint (MissingPermission) lo reconozca;
        // hasNotificationPermission() ya filtra antes de llegar aquí.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private fun buildContentIntent(requestCode: Int, destinationRoute: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_TO, destinationRoute)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val EXTRA_NAVIGATE_TO = "navigate_to"
    }
}
