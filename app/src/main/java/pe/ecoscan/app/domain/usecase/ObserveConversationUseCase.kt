package pe.ecoscan.app.domain.usecase

import kotlinx.coroutines.flow.Flow
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.repository.ChatRepository
import javax.inject.Inject

class ObserveConversationUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    operator fun invoke(): Flow<List<ChatMessage>> = repository.observeConversation()
}