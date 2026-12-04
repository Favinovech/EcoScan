package pe.ecoscan.app.domain.notification

// IDs de los 4 canales de notificación fijos de EcoScan (HU09, parte 2). Android no permite
// cambiar el sonido ni la vibración de un canal después de crearlo, así que en vez de un canal
// configurable existe uno por cada combinación posible.
object NotificationChannelIds {
    const val SOUND_AND_VIBRATION = "ecoscan_sonido_vibracion"
    const val VIBRATION_ONLY = "ecoscan_solo_vibracion"
    const val SOUND_ONLY = "ecoscan_solo_sonido"
    const val SILENT = "ecoscan_silencioso"

    // HU13: mismas 4 combinaciones que arriba, pero agrupadas en Android bajo "Hábitos de
    // reciclaje" (NotificationChannelGroup, ver NotificationChannels.kt) para que el usuario
    // pueda silenciar las alertas de hábitos sin afectar los recordatorios ni los mensajes FCM.
    const val HABITS_GROUP = "ecoscan_habitos_reciclaje"
    const val HABITS_SOUND_AND_VIBRATION = "ecoscan_habitos_sonido_vibracion"
    const val HABITS_VIBRATION_ONLY = "ecoscan_habitos_solo_vibracion"
    const val HABITS_SOUND_ONLY = "ecoscan_habitos_solo_sonido"
    const val HABITS_SILENT = "ecoscan_habitos_silencioso"
}

// Función pura (sin Android) para poder probarla con JUnit normal, igual que
// calculateInitialDelayMillis en domain/schedule.
fun selectNotificationChannelId(soundEnabled: Boolean, vibrationEnabled: Boolean): String = when {
    soundEnabled && vibrationEnabled -> NotificationChannelIds.SOUND_AND_VIBRATION
    vibrationEnabled -> NotificationChannelIds.VIBRATION_ONLY
    soundEnabled -> NotificationChannelIds.SOUND_ONLY
    else -> NotificationChannelIds.SILENT
}

// Misma lógica que selectNotificationChannelId, pero con los ids del grupo "Hábitos de
// reciclaje" (HU13 criterio 5).
fun selectHabitAlertChannelId(soundEnabled: Boolean, vibrationEnabled: Boolean): String = when {
    soundEnabled && vibrationEnabled -> NotificationChannelIds.HABITS_SOUND_AND_VIBRATION
    vibrationEnabled -> NotificationChannelIds.HABITS_VIBRATION_ONLY
    soundEnabled -> NotificationChannelIds.HABITS_SOUND_ONLY
    else -> NotificationChannelIds.HABITS_SILENT
}
