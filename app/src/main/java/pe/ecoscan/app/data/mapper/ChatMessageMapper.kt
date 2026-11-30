package pe.ecoscan.app.data.mapper

import pe.ecoscan.app.data.local.entity.ChatMessageEntity
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.ReplySource

fun ChatMessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    role = ChatRole.entries.firstOrNull { it.name == role } ?: ChatRole.BOT,
    text = text,
    createdAt = createdAt,
    source = ReplySource.entries.firstOrNull { it.name == source } ?: ReplySource.AI
)

fun ChatMessage.toEntity(userId: String): ChatMessageEntity = ChatMessageEntity(
    id = id,
    userId = userId,
    role = role.name,
    text = text,
    createdAt = createdAt,
    source = source.name
)