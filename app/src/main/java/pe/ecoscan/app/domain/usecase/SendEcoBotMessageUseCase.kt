package pe.ecoscan.app.domain.usecase

import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.repository.ChatRepository
import javax.inject.Inject

// Valida la pregunta, arma los datos del usuario y se la entrega al repositorio del chat.
class SendEcoBotMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository,
    private val buildContext: BuildEcoBotContextUseCase
) {

    suspend operator fun invoke(text: String): Result<ChatMessage> {
        val question = text.trim()
        return when {
            question.isEmpty() ->
                Result.failure(IllegalArgumentException("Escribe o di tu pregunta."))
            question.length > MAX_QUESTION_LENGTH ->
                Result.failure(IllegalArgumentException("La pregunta es muy larga (máximo $MAX_QUESTION_LENGTH caracteres)."))
            else -> chatRepository.sendMessage(question, buildContext(question))
        }
    }

    companion object {
        const val MAX_QUESTION_LENGTH = 500
    }
}