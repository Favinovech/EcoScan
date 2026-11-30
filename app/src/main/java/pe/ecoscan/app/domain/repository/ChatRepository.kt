package pe.ecoscan.app.domain.repository

import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.EcoBotContext

interface ChatRepository {

    // Conversación del usuario con sesión, de la más antigua a la más reciente. Sale de Room,
    // así que se ve completa aunque no haya internet.
    fun observeConversation(): Flow<List<ChatMessage>>

    // Guarda la pregunta, obtiene la respuesta y la guarda también. La respuesta viene de la IA
    // y, si no hay conexión o la IA falla, de la base local de respaldo (ReplySource.LOCAL).
    // Devuelve el mensaje del bot.
    suspend fun sendMessage(text: String, context: EcoBotContext): Result<ChatMessage>

    suspend fun clearConversation(): Result<Unit>
}