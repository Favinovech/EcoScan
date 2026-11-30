package pe.ecoscan.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Fila de la tabla "chat_messages": la conversación con EcoBot, para que persista entre
// sesiones y se pueda ver sin conexión (HU12).
// role y source guardan el nombre del enum (ChatRole y ReplySource) como texto, así no hace
// falta un TypeConverter nuevo. userId separa las conversaciones de cada cuenta.
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val userId: String,
    val role: String,
    val text: String,
    val createdAt: Long,
    val source: String
)