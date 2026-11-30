package pe.ecoscan.app.data.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.ecoscan.app.domain.chat.toSpeakableText
import pe.ecoscan.app.domain.repository.VoiceOutput
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private const val UTTERANCE_ID = "ecobot"

// Respuesta hablada con Text-to-Speech de Android (HU12). El motor se crea la primera vez que
// se pide hablar y, mientras termina de iniciar, el texto queda en espera.
@Singleton
class AndroidVoiceOutput @Inject constructor(
    @ApplicationContext private val context: Context
) : VoiceOutput {

    private val _isSpeaking = MutableStateFlow(false)
    override val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var pendingText: String? = null

    @Synchronized
    override fun speak(text: String) {
        val speakable = toSpeakableText(text)
        if (speakable.isEmpty()) return

        val engine = tts
        if (engine == null) {
            pendingText = speakable
            tts = TextToSpeech(context) { status -> onEngineInitialized(status) }
        } else if (isReady) {
            engine.speak(speakable, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        } else {
            pendingText = speakable
        }
    }

    @Synchronized
    override fun stop() {
        pendingText = null
        tts?.stop()
        _isSpeaking.value = false
    }

    @Synchronized
    private fun onEngineInitialized(status: Int) {
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            tts = null
            pendingText = null
            return
        }
        // Si el teléfono no tiene voz en español se usa la voz por defecto del motor.
        selectSpanishVoice(engine)
        isReady = true
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }
        })
        pendingText?.let { engine.speak(it, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID) }
        pendingText = null
    }

    // Prueba español de Perú y, si el teléfono no lo tiene, otras variantes del español.
    private fun selectSpanishVoice(engine: TextToSpeech): Boolean {
        val candidates = listOf(Locale("es", "PE"), Locale("es", "US"), Locale("es", "ES"), Locale("es"))
        return candidates.any { locale ->
            val result = engine.setLanguage(locale)
            result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }
}