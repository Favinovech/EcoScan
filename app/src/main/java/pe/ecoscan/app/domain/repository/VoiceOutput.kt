package pe.ecoscan.app.domain.repository

import kotlinx.coroutines.flow.StateFlow

// Respuesta hablada con Text-to-Speech (HU12).
interface VoiceOutput {

    val isSpeaking: StateFlow<Boolean>

    // Lee el texto en voz alta; si ya estaba hablando, reemplaza lo anterior.
    fun speak(text: String)

    fun stop()
}