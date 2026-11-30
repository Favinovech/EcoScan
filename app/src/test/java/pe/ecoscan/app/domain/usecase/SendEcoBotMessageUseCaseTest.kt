package pe.ecoscan.app.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.model.EcoBotContext
import pe.ecoscan.app.domain.repository.ChatRepository

class SendEcoBotMessageUseCaseTest {

    private val chatRepository = mockk<ChatRepository>()
    private val buildContext = mockk<BuildEcoBotContextUseCase>()
    private val useCase = SendEcoBotMessageUseCase(chatRepository, buildContext)

    private val context = EcoBotContext(totalPoints = 50)
    private val reply = ChatMessage(id = 2, role = ChatRole.BOT, text = "respuesta", createdAt = 2L)

    @Test
    fun `una pregunta vacia devuelve error y no llama al repositorio`() = runTest {
        val result = useCase("   ")

        assertTrue(result.isFailure)
        assertEquals("Escribe o di tu pregunta.", result.exceptionOrNull()?.message)
        coVerify(exactly = 0) { chatRepository.sendMessage(any(), any()) }
    }

    @Test
    fun `una pregunta demasiado larga devuelve error`() = runTest {
        val result = useCase("a".repeat(SendEcoBotMessageUseCase.MAX_QUESTION_LENGTH + 1))

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { chatRepository.sendMessage(any(), any()) }
    }

    @Test
    fun `una pregunta valida se envia sin espacios sobrantes y con los datos del usuario`() = runTest {
        coEvery { buildContext(any(), any()) } returns context
        coEvery { chatRepository.sendMessage(any(), any()) } returns Result.success(reply)

        val result = useCase("  ¿Cómo reciclo vidrio?  ")

        assertEquals(reply, result.getOrNull())
        coVerify { chatRepository.sendMessage("¿Cómo reciclo vidrio?", context) }
    }

    @Test
    fun `el contexto se arma con la pregunta ya limpia`() = runTest {
        coEvery { buildContext(any(), any()) } returns context
        coEvery { chatRepository.sendMessage(any(), any()) } returns Result.success(reply)

        useCase("  hola  ")

        coVerify { buildContext("hola", any()) }
    }

    @Test
    fun `si el repositorio falla devuelve su error`() = runTest {
        coEvery { buildContext(any(), any()) } returns context
        coEvery { chatRepository.sendMessage(any(), any()) } returns
                Result.failure(IllegalStateException("Inicia sesión para usar EcoBot."))

        val result = useCase("hola")

        assertEquals("Inicia sesión para usar EcoBot.", result.exceptionOrNull()?.message)
    }
}