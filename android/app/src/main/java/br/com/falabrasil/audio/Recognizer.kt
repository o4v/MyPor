package br.com.falabrasil.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * One-shot pt-BR recognition for microphone practice.
 *
 * It reports what the recogniser heard, word for word. That is not an accent
 * score — the platform recogniser is tolerant of foreign accents, so a pass
 * only means it understood the words.
 */
class Recognizer(private val context: Context) {

    private var engine: SpeechRecognizer? = null

    var listening by mutableStateOf(false)
        private set
    var transcript by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun available(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        transcript = ""
        error = null
        val speech = engine ?: SpeechRecognizer.createSpeechRecognizer(context).also { engine = it }
        speech.setRecognitionListener(listener)
        try {
            speech.startListening(intent())
            listening = true
        } catch (e: Exception) {
            listening = false
            error = "Não foi possível abrir o microfone."
        }
    }

    fun stop() {
        engine?.stopListening()
        listening = false
    }

    fun destroy() {
        engine?.destroy()
        engine = null
        listening = false
    }

    private fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            listening = true
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            listening = false
        }

        override fun onError(errorCode: Int) {
            listening = false
            error = when (errorCode) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "Não ouvi nada. Tente de novo mais perto do microfone."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Permissão do microfone negada."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Este reconhecedor precisa de conexão com a internet."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "O reconhecedor está ocupado. Tente de novo."
                else -> "Não foi possível reconhecer a fala."
            }
        }

        override fun onResults(results: Bundle?) {
            listening = false
            transcript = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!partial.isNullOrBlank()) transcript = partial
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
