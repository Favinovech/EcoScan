package pe.ecoscan.app.domain.notification

import pe.ecoscan.app.domain.model.HabitAlert

// Implementada en data con la notificación visual real (HU13 criterio 5), respetando el
// interruptor maestro del perfil y las preferencias de sonido/vibración de la HU09. notify() es
// suspend por la misma razón que ReminderNotifier.notify(): necesita leer esas preferencias de
// forma asíncrona antes de mostrar la notificación.
interface HabitAlertNotifier {
    suspend fun notify(alert: HabitAlert)
}
