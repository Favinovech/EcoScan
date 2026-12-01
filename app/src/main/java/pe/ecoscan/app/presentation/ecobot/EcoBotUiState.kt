package pe.ecoscan.app.presentation.ecobot

import pe.ecoscan.app.domain.model.ChatMessage

data class EcoBotUiState(
    // Conversación guardada en Room, de la más antigua a la más reciente.
    val messages: List<ChatMessage> = emptyList(),
    // Texto que el usuario está escribiendo.
    val input: String = "",
    // true mientras se espera la respuesta de EcoBot.
    val isThinking: Boolean = false,
    // Reconocimiento de voz: el micrófono está escuchando y, mientras tanto, el texto parcial.
    val isListening: Boolean = false,
    val partialSpeech: String = "",
    // EcoBot está leyendo una respuesta en voz alta.
    val isSpeaking: Boolean = false,
    // Si está activo, cada respuesta nueva se lee en voz alta automáticamente.
    val speakReplies: Boolean = false,
    // Mensaje de una sola vez (Snackbar).
    val errorMessage: String? = null
)