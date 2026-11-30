package pe.ecoscan.app.presentation.ecobot

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.model.ChatRole
import pe.ecoscan.app.domain.repository.VoiceInput
import pe.ecoscan.app.domain.repository.VoiceInputEvent
import pe.ecoscan.app.domain.repository.VoiceOutput
import pe.ecoscan.app.domain.usecase.ClearConversationUseCase
import pe.ecoscan.app.domain.usecase.ObserveConversationUseCase
import pe.ecoscan.app.domain.usecase.SendEcoBotMessageUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class EcoBotViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeDispatcherProvider = object : DispatcherProvider {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
    }

    // Salida de voz falsa: guarda lo que se le pidió leer.
    private class FakeVoiceOutput : VoiceOutput {
        private val speaking = MutableStateFlow(false)
        override val isSpeaking: StateFlow<Boolean> = speaking
        val spoken = mutableListOf<String>()
        var stopCount = 0

        override fun speak(text: String) {
            spoken += text
            speaking.value = true
        }

        override fun stop() {
            stopCount++
            speaking.value = false
        }
    }

    private val conversation = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val observeConversation = mockk<ObserveConversationUseCase>()
    private val sendMessage = mockk<SendEcoBotMessageUseCase>()
    private val clearConversation = mockk<ClearConversationUseCase>()
    private val voiceInput = mockk<VoiceInput>()
    private val voiceOutput = FakeVoiceOutput()

    private val botReply = ChatMessage(id = 2, role = ChatRole.BOT, text = "Enjuágala y aplástala.", createdAt = 2L)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { observeConversation() } returns conversation
        coEvery { sendMessage(any()) } returns Result.success(botReply)
        coEvery { clearConversation() } returns Result.success(Unit)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = EcoBotViewModel(
        observeConversationUseCase = observeConversation,
        sendEcoBotMessageUseCase = sendMessage,
        clearConversationUseCase = clearConversation,
        voiceInput = voiceInput,
        voiceOutput = voiceOutput,
        dispatcherProvider = fakeDispatcherProvider
    )

    // ---- Conversación ----

    @Test
    fun `el estado inicial esta vacio`() {
        assertEquals(EcoBotUiState(), createViewModel().uiState.value)
    }

    @Test
    fun `muestra los mensajes guardados de la conversacion`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        conversation.value = listOf(
            ChatMessage(1, ChatRole.USER, "hola", 1L),
            botReply
        )
        advanceUntilIdle()

        assertEquals(listOf("hola", "Enjuágala y aplástala."), viewModel.uiState.value.messages.map { it.text })
    }

    // ---- Enviar texto ----

    @Test
    fun `enviar manda la pregunta sin espacios sobrantes y limpia el cuadro de texto`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onInputChange("  ¿Cómo reciclo vidrio?  ")

        viewModel.onSendClicked()
        assertTrue("Mientras espera la respuesta debe estar pensando", viewModel.uiState.value.isThinking)
        assertEquals("", viewModel.uiState.value.input)
        advanceUntilIdle()

        coVerify { sendMessage("¿Cómo reciclo vidrio?") }
        assertFalse(viewModel.uiState.value.isThinking)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `enviar un texto en blanco no hace nada`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onInputChange("   ")

        viewModel.onSendClicked()
        advanceUntilIdle()

        coVerify(exactly = 0) { sendMessage(any()) }
        assertFalse(viewModel.uiState.value.isThinking)
    }

    @Test
    fun `no se envia una segunda pregunta mientras se espera la respuesta`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onSuggestionClicked("primera")
        viewModel.onSuggestionClicked("segunda")
        advanceUntilIdle()

        coVerify(exactly = 1) { sendMessage(any()) }
    }

    @Test
    fun `el texto se recorta al maximo permitido`() {
        val viewModel = createViewModel()

        viewModel.onInputChange("a".repeat(600))

        assertEquals(SendEcoBotMessageUseCase.MAX_QUESTION_LENGTH, viewModel.uiState.value.input.length)
    }

    @Test
    fun `si falla el envio devuelve la pregunta al cuadro de texto y muestra el error`() = runTest(testDispatcher) {
        coEvery { sendMessage(any()) } returns Result.failure(IllegalStateException("Inicia sesión para usar EcoBot."))
        val viewModel = createViewModel()
        viewModel.onInputChange("hola")

        viewModel.onSendClicked()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("hola", state.input)
        assertEquals("Inicia sesión para usar EcoBot.", state.errorMessage)
        assertFalse(state.isThinking)
    }

    @Test
    fun `una pregunta sugerida se envia directamente`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onSuggestionClicked("¿Cuántos EcoPuntos llevo?")
        advanceUntilIdle()

        coVerify { sendMessage("¿Cuántos EcoPuntos llevo?") }
    }

    @Test
    fun `clearError limpia el mensaje de error`() {
        val viewModel = createViewModel()
        viewModel.onMicPermissionDenied()

        viewModel.clearError()

        assertNull(viewModel.uiState.value.errorMessage)
    }

    // ---- Respuesta hablada ----

    @Test
    fun `por defecto la respuesta no se lee en voz alta`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onSuggestionClicked("hola")
        advanceUntilIdle()

        assertTrue(voiceOutput.spoken.isEmpty())
    }

    @Test
    fun `con la lectura automatica activa la respuesta se lee en voz alta`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onToggleSpeakReplies()

        viewModel.onSuggestionClicked("hola")
        advanceUntilIdle()

        assertEquals(listOf("Enjuágala y aplástala."), voiceOutput.spoken)
    }

    @Test
    fun `desactivar la lectura automatica detiene la voz`() {
        val viewModel = createViewModel()
        viewModel.onToggleSpeakReplies()
        val stopsBefore = voiceOutput.stopCount

        viewModel.onToggleSpeakReplies()

        assertFalse(viewModel.uiState.value.speakReplies)
        assertEquals(stopsBefore + 1, voiceOutput.stopCount)
    }

    @Test
    fun `tocar el altavoz lee la respuesta y tocarlo de nuevo la detiene`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSpeakClicked(botReply)
        advanceUntilIdle()
        assertEquals(listOf("Enjuágala y aplástala."), voiceOutput.spoken)
        assertTrue(viewModel.uiState.value.isSpeaking)

        viewModel.onSpeakClicked(botReply)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSpeaking)
        assertEquals(1, voiceOutput.spoken.size)
    }

    @Test
    fun `enviar una pregunta nueva calla la voz anterior`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        val stopsBefore = voiceOutput.stopCount

        viewModel.onSuggestionClicked("hola")
        advanceUntilIdle()

        assertTrue(voiceOutput.stopCount > stopsBefore)
    }

    // ---- Voz de entrada ----

    @Test
    fun `una frase reconocida por voz se envia como pregunta`() = runTest(testDispatcher) {
        every { voiceInput.listen() } returns flowOf(
            VoiceInputEvent.Ready,
            VoiceInputEvent.Partial("cómo reciclo"),
            VoiceInputEvent.Final("cómo reciclo vidrio")
        )
        val viewModel = createViewModel()

        viewModel.onMicClicked()
        advanceUntilIdle()

        coVerify { sendMessage("cómo reciclo vidrio") }
        val state = viewModel.uiState.value
        assertFalse(state.isListening)
        assertEquals("", state.partialSpeech)
    }

    @Test
    fun `mientras escucha muestra el texto parcial`() = runTest(testDispatcher) {
        every { voiceInput.listen() } returns flow {
            emit(VoiceInputEvent.Ready)
            emit(VoiceInputEvent.Partial("cómo recic"))
            awaitCancellation()
        }
        val viewModel = createViewModel()

        viewModel.onMicClicked()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isListening)
        assertEquals("cómo recic", viewModel.uiState.value.partialSpeech)
    }

    @Test
    fun `tocar el microfono mientras escucha detiene la escucha`() = runTest(testDispatcher) {
        every { voiceInput.listen() } returns flow {
            emit(VoiceInputEvent.Ready)
            awaitCancellation()
        }
        val viewModel = createViewModel()
        viewModel.onMicClicked()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isListening)

        viewModel.onMicClicked()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isListening)
        assertEquals("", viewModel.uiState.value.partialSpeech)
        coVerify(exactly = 0) { sendMessage(any()) }
    }

    @Test
    fun `un error del reconocimiento de voz se muestra y apaga el microfono`() = runTest(testDispatcher) {
        every { voiceInput.listen() } returns flowOf(
            VoiceInputEvent.Ready,
            VoiceInputEvent.Error("No te escuché bien. Inténtalo de nuevo.")
        )
        val viewModel = createViewModel()

        viewModel.onMicClicked()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("No te escuché bien. Inténtalo de nuevo.", state.errorMessage)
        assertFalse(state.isListening)
    }

    @Test
    fun `al empezar a escuchar se calla la voz del bot`() = runTest(testDispatcher) {
        every { voiceInput.listen() } returns flowOf(VoiceInputEvent.Ready)
        val viewModel = createViewModel()
        val stopsBefore = voiceOutput.stopCount

        viewModel.onMicClicked()
        advanceUntilIdle()

        assertTrue(voiceOutput.stopCount > stopsBefore)
    }

    @Test
    fun `sin permiso del microfono se avisa al usuario`() {
        val viewModel = createViewModel()

        viewModel.onMicPermissionDenied()

        assertTrue(viewModel.uiState.value.errorMessage!!.contains("micrófono"))
    }

    // ---- Borrar conversación ----

    @Test
    fun `borrar la conversacion llama al caso de uso`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onClearConversation()
        advanceUntilIdle()

        coVerify { clearConversation() }
    }

    @Test
    fun `si no se puede borrar muestra el error`() = runTest(testDispatcher) {
        coEvery { clearConversation() } returns Result.failure(IllegalStateException("Inicia sesión para usar EcoBot."))
        val viewModel = createViewModel()

        viewModel.onClearConversation()
        advanceUntilIdle()

        assertEquals("Inicia sesión para usar EcoBot.", viewModel.uiState.value.errorMessage)
    }
}