package pe.ecoscan.app.data.remote.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.chat.EcoBotPrompt
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.repository.EcoBotAssistant
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

// EcoBot con Gemini a través de Firebase AI Logic (Vertex AI en Firebase, backend "global").
// La clave de la API no está en la app: Firebase la guarda y hace de intermediario.
@Singleton
class GeminiEcoBotAssistant @Inject constructor(
    private val dispatcherProvider: DispatcherProvider
) : EcoBotAssistant {

    // El modelo se crea la primera vez que se usa, no al iniciar la app: así, si Firebase no
    // está inicializado, el error ocurre dentro de reply() y se convierte en un Result.failure.
    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.vertexAI(location = "global")).generativeModel(
            modelName = EcoBotConfig.MODEL_NAME,
            generationConfig = generationConfig {
                temperature = EcoBotConfig.TEMPERATURE
                maxOutputTokens = EcoBotConfig.MAX_OUTPUT_TOKENS
            },
            systemInstruction = content { text(EcoBotPrompt.systemInstruction) }
        )
    }

    override suspend fun reply(
        question: String,
        history: List<ChatMessage>,
        context: EcoBotContext
    ): Result<String> = withContext(dispatcherProvider.io) {
        try {
            val turns = EcoBotPrompt.buildTurns(history, question, context)
                .map { turn -> content(role = turn.role) { text(turn.text) } }

            val response = withTimeoutOrNull(EcoBotConfig.RESPONSE_TIMEOUT_MS) {
                model.generateContent(turns)
            } ?: return@withContext Result.failure(IOException("La IA tardó demasiado en responder."))

            val text = response.text?.trim()
            if (text.isNullOrEmpty()) {
                Result.failure(IllegalStateException("La IA no devolvió texto (respuesta vacía o bloqueada)."))
            } else {
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}