package br.com.falabrasil.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale
import java.util.UUID

/**
 * Thin wrapper over Android's TextToSpeech, locked to Brazilian Portuguese.
 * If no pt-BR voice is installed the app still runs and the UI shows a notice.
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {

    private var engine: TextToSpeech? = TextToSpeech(context.applicationContext, this)

    var ready: Boolean = false
        private set
    var hasBrazilian: Boolean = false
        private set
    var voiceCount: Int = 0
        private set

    var rate: Float = 1.0f
        private set

    private var pendingText: String? = null

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val tts = engine ?: return
        val result = tts.setLanguage(Locale("pt", "BR"))
        hasBrazilian = result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED
        voiceCount = tts.voices?.count { it.locale.language == "pt" } ?: 0
        tts.setSpeechRate(rate)
        tts.setPitch(1.0f)
        ready = true
        pendingText?.let { speak(it); pendingText = null }
    }

    fun brazilianVoices(): List<Voice> =
        engine?.voices?.filter { it.locale.language == "pt" }?.sortedBy { it.name } ?: emptyList()

    fun selectVoice(voice: Voice) {
        engine?.voice = voice
    }

    fun setRate(value: Float) {
        rate = value.coerceIn(0.4f, 1.6f)
        engine?.setSpeechRate(rate)
    }

    fun speak(text: String, slow: Boolean = false) {
        if (text.isBlank()) return
        val tts = engine
        if (tts == null || !ready || !hasBrazilian) {
            pendingText = text
            return
        }
        tts.setSpeechRate(if (slow) (rate * 0.6f).coerceAtLeast(0.3f) else rate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        engine?.stop()
    }

    fun shutdown() {
        engine?.stop()
        engine?.shutdown()
        engine = null
        ready = false
    }
}
