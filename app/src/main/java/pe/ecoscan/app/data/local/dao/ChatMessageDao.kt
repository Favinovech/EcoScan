package pe.ecoscan.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.data.local.entity.ChatMessageEntity

@Dao
interface ChatMessageDao {

    // Conversación completa del usuario, de la más antigua a la más reciente.
    @Query("SELECT * FROM chat_messages WHERE userId = :uid ORDER BY createdAt ASC, id ASC")
    fun observeByUser(uid: String): Flow<List<ChatMessageEntity>>

    // Los últimos mensajes, del más reciente al más antiguo (el repositorio los invierte).
    @Query("SELECT * FROM chat_messages WHERE userId = :uid ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun getRecent(uid: String, limit: Int): List<ChatMessageEntity>

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE userId = :uid")
    suspend fun deleteByUser(uid: String)

    // Conserva solo los últimos mensajes de la conversación para que la tabla no crezca sin límite.
    @Query(
        "DELETE FROM chat_messages WHERE userId = :uid AND id NOT IN (" +
                "SELECT id FROM chat_messages WHERE userId = :uid " +
                "ORDER BY createdAt DESC, id DESC LIMIT :keep)"
    )
    suspend fun trimToLast(uid: String, keep: Int)
}