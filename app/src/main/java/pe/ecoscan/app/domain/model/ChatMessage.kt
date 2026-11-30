package pe.ecoscan.app.domain.model

// Quién escribió el mensaje del chat con EcoBot (HU12).
enum class ChatRole { USER, BOT }

// De dónde salió la respuesta del bot: del modelo de IA (Gemini) o de la base local de
// respaldo, que se usa cuando no hay conexión o la IA no responde.
enum class ReplySource { AI, LOCAL }

data class ChatMessage(
    val id: Long = 0L,
    val role: ChatRole,
    val text: String,
    // Fecha de creación en epoch millis.
    val createdAt: Long,
    val source: ReplySource = ReplySource.AI
)
//Cambios de la app