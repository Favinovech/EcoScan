package pe.ecoscan.app.data.mapper

import org.junit.Assert.assertEquals
import org.junit.Test
import pe.ecoscan.app.data.local.entity.ChatMessageEntity
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.ReplySource

class ChatMessageMapperTest {

    @Test
    fun `entity a domain conserva todos los campos`() {
        val entity = ChatMessageEntity(
            id = 7, userId = "uid-1", role = "BOT", text = "hola", createdAt = 123L, source = "LOCAL"
        )

        val message = entity.toDomain()

        assertEquals(7L, message.id)
        assertEquals(ChatRole.BOT, message.role)
        assertEquals("hola", message.text)
        assertEquals(123L, message.createdAt)
        assertEquals(ReplySource.LOCAL, message.source)
    }

    @Test
    fun `domain a entity agrega el usuario y guarda los enums como texto`() {
        val message = ChatMessage(id = 3, role = ChatRole.USER, text = "pregunta", createdAt = 9L, source = ReplySource.AI)

        val entity = message.toEntity(userId = "uid-1")

        assertEquals("uid-1", entity.userId)
        assertEquals("USER", entity.role)
        assertEquals("AI", entity.source)
    }

    @Test
    fun `ida y vuelta no pierde datos`() {
        val original = ChatMessage(id = 5, role = ChatRole.BOT, text = "respuesta", createdAt = 77L, source = ReplySource.LOCAL)

        assertEquals(original, original.toEntity("uid-1").toDomain())
    }

    @Test
    fun `un rol o un origen desconocido usa valores seguros`() {
        val entity = ChatMessageEntity(
            id = 1, userId = "uid-1", role = "ALIEN", text = "x", createdAt = 1L, source = "OTRO"
        )

        val message = entity.toDomain()

        assertEquals(ChatRole.BOT, message.role)
        assertEquals(ReplySource.AI, message.source)
    }
}