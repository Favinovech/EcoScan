package pe.ecoscan.app.presentation.ecobot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.ecoscan.app.core.common.DispatcherProvider
import pe.ecoscan.app.domain.model.ChatMessage
import pe.ecoscan.app.domain.repository.VoiceInput
import pe.ecoscan.app.domain.repository.VoiceInputEvent
import pe.ecoscan.app.domain.repository.VoiceOutput
import pe.ecoscan.app.domain.usecase.ClearConversationUseCase
import pe.ecoscan.app.domain.usecase.ObserveConversationUseCase
import pe.ecoscan.app.domain.usecase.SendEcoBotMessageUseCase
import javax.inject.Inject

@HiltViewModel
class EcoBotViewModel @Inject constructor(
    observeConversationUseCase: ObserveConversationUseCase,
    private val sendEcoBotMessageUseCase: SendEcoBotMessageUseCase,
    private val clearConversationUseCase: ClearConversationUseCase,
    private val voiceInput: VoiceInput,
    private val voiceOutput: VoiceOutput,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(EcoBotUiState())
    val uiState: StateFlow<EcoBotUiState> = _uiState.asStateFlow()

    private var listenJob: Job? = null

    init {
        // La conversación sale de Room: se actualiza sola cada vez que llega un mensaje.
        observeConversationUseCase()
            .onEach { messages -> _uiState.update { it.copy(messages = messages) } }
            .catch { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "No se pudo cargar la conversación")
                }
            }
            .launchIn(viewModelScope)

        voiceOutput.isSpeaking
            .onEach { speaking -> _uiState.update { it.copy(isSpeaking = speaking) } }
            .launchIn(viewModelScope)
    }

    // ---- Texto ----

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value.take(SendEcoBotMessageUseCase.MAX_QUESTION_LENGTH)) }
    }

    fun onSendClicked() {
        sendQuestion(_uiState.value.input)
    }

    // Preguntas sugeridas de la pantalla de bienvenida.
    fun onSuggestionClicked(question: String) {
        sendQuestion(question)
    }

    private fun sendQuestion(text: String) {
        val question = text.trim()
        if (question.isEmpty() || _uiState.value.isThinking) return

        voiceOutput.stop()
        _uiState.update {
            it.copy(input = "", partialSpeech = "", isThinking = true, errorMessage = null)
        }
        viewModelScope.launch(dispatcherProvider.main) {
            sendEcoBotMessageUseCase(question)
                .onSuccess { reply -> onReplyReceived(reply) }
                .onFailure { error ->
                    // Se devuelve la pregunta al cuadro de texto para que no se pierda.
                    _uiState.update {
                        it.copy(
                            isThinking = false,
                            input = question,
                            errorMessage = error.message ?: "No se pudo enviar tu pregunta"
                        )
                    }
                }
        }
    }

    private fun onReplyReceived(reply: ChatMessage) {
        _uiState.update { it.copy(isThinking = false) }
        if (_uiState.value.speakReplies) voiceOutput.speak(reply.text)
    }

    // ---- Voz: entrada (SpeechRecognizer) ----

    // La pantalla comprueba el permiso del micrófono antes de llamar a esta función.
    fun onMicClicked() {
        if (_uiState.value.isListening) stopListening() else startListening()
    }

    fun onMicPermissionDenied() {
        _uiState.update {
            it.copy(errorMessage = "Para usar tu voz, permite el acceso al micrófono en los ajustes de la app.")
        }
    }

    private fun startListening() {
        if (_uiState.value.isThinking) return
        // Se calla el bot para que el micrófono no capte su propia voz.
        voiceOutput.stop()
        listenJob?.cancel()
        listenJob = viewModelScope.launch(dispatcherProvider.main) {
            voiceInput.listen().collect { event ->
                when (event) {
                    VoiceInputEvent.Ready ->
                        _uiState.update { it.copy(isListening = true, partialSpeech = "") }
                    is VoiceInputEvent.Partial ->
                        _uiState.update { it.copy(partialSpeech = event.text) }
                    is VoiceInputEvent.Final -> {
                        _uiState.update { it.copy(isListening = false, partialSpeech = "") }
                        sendQuestion(event.text)
                    }
                    is VoiceInputEvent.Error ->
                        _uiState.update {
                            it.copy(isListening = false, partialSpeech = "", errorMessage = event.message)
                        }
                }
            }
            // El flujo terminó (reconocimiento completo o error): el micrófono ya no escucha.
            _uiState.update { it.copy(isListening = false, partialSpeech = "") }
        }
    }

    private fun stopListening() {
        listenJob?.cancel()
        _uiState.update { it.copy(isListening = false, partialSpeech = "") }
    }

    // ---- Voz: salida (Text-to-Speech) ----

    // Lee la respuesta en voz alta; si ya estaba leyendo, se detiene.
    fun onSpeakClicked(message: ChatMessage) {
        if (_uiState.value.isSpeaking) voiceOutput.stop() else voiceOutput.speak(message.text)
    }

    fun onToggleSpeakReplies() {
        val enabled = !_uiState.value.speakReplies
        _uiState.update { it.copy(speakReplies = enabled) }
        if (!enabled) voiceOutput.stop()
    }

    // ---- Conversación ----

    fun onClearConversation() {
        voiceOutput.stop()
        viewModelScope.launch(dispatcherProvider.main) {
            clearConversationUseCase().onFailure { error ->
                _uiState.update { it.copy(errorMessage = error.message ?: "No se pudo borrar la conversación") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        voiceOutput.stop()
        super.onCleared()
    }
}