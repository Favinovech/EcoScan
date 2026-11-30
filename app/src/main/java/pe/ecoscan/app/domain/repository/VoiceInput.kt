package pe.ecoscan.app.domain.repository

import kotlinx.coroutines.flow.Flow

// Eventos del reconocimiento de voz (HU12).
sealed interface VoiceInputEvent {
    // El micrófono ya está escuchando.
    data object Ready : VoiceInputEvent

    // Texto parcial mientras la persona todavía habla.
    data class Partial(val text: String) : VoiceInputEvent

    // Texto final reconocido. Después de este evento el flujo termina.
    data class Final(val text: String) : VoiceInputEvent

    // Algo falló: el mensaje ya viene listo para mostrar al usuario.
    data class Error(val message: String) : VoiceInputEvent
}

interface VoiceInput {

    // Escucha una sola frase. El flujo termina al reconocerla o al fallar; cancelar la
    // recolección detiene el micrófono.
    fun listen(): Flow<VoiceInputEvent>
}