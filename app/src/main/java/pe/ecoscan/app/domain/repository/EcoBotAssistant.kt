package pe.ecoscan.app.domain.repository

import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.EcoBotContext

// El modelo de IA que responde las preguntas (Gemini). Es una interfaz para que el
// repositorio no dependa de Firebase y se pueda probar con una respuesta falsa.
interface EcoBotAssistant {

    // history son los mensajes anteriores, sin incluir la pregunta actual.
    suspend fun reply(question: String, history: List<ChatMessage>, context: EcoBotContext): Result<String>
}