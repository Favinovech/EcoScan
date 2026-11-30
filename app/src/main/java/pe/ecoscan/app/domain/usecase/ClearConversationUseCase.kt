package pe.ecoscan.app.domain.usecase

import pe.ecoscan.app.domain.repository.ChatRepository
import javax.inject.Inject

class ClearConversationUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(): Result<Unit> = repository.clearConversation()
}