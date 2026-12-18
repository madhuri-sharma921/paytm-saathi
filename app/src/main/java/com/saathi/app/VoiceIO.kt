package com.saathi.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.saathi.core.Lang
import com.saathi.core.Msg
import java.util.Locale

/**
 * Voice in and voice out, using only what ships with Android:
 *  - SpeechRecognizer (Google speech services) for Hindi and English input
 *  - TextToSpeech for spoken replies and repayment reminders
 * In production the same two calls would sit behind Bhashini ASR/TTS for more Indian languages.
 */
class VoiceIO(private val ctx: Context) {
    var listening by mutableStateOf(false)
        private set
    var partial by mutableStateOf("")
        private set
    var notice by mutableStateOf<Msg?>(null)
        private set

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null

    init {
        tts = TextToSpeech(ctx) { status -> ttsReady = status == TextToSpeech.SUCCESS }
    }

    fun clearNotice() { notice = null }

    fun speak(text: String, lang: Lang) {
        val t = tts ?: return
        if (!ttsReady) return
        val r = t.setLanguage(Locale.forLanguageTag(lang.tag))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            notice = Msg(
                "No voice installed for this language. Install it in Settings > Text-to-speech.",
                "इस भाषा की आवाज़ इंस्टॉल नहीं है। Settings > Text-to-speech में इंस्टॉल करें।"
            )
            return
        }
        t.speak(forSpeech(text, lang), TextToSpeech.QUEUE_ADD, null, "saathi-" + System.nanoTime())
    }

    fun stopSpeaking() { tts?.stop() }

    fun available(): Boolean = SpeechRecognizer.isRecognitionAvailable(ctx)

    fun startListening(lang: Lang, onFinal: (String) -> Unit) {
        if (!available()) {
            notice = Msg(
                "Speech recognition is not available on this device. Type your message instead.",
                "इस फोन पर बोलकर पहचान उपलब्ध नहीं है। कृपया टाइप करें।"
            )
            return
        }
        stopListening()
        stopSpeaking()
        partial = ""
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onPartialResults(partialResults: Bundle?) {
                partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
            }
            override fun onResults(results: Bundle?) {
                listening = false
                partial = ""
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) onFinal(text)
                else notice = Msg("I did not catch that. Tap the mic and try again.", "मैं समझ नहीं पाई। माइक दबाकर फिर बोलें।")
            }
            override fun onError(error: Int) {
                listening = false
                partial = ""
                notice = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        Msg("I did not catch that. Tap the mic and try again.", "मैं समझ नहीं पाई। माइक दबाकर फिर बोलें।")
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        Msg("Voice needs internet on this phone. Type your message instead.", "इस फोन पर आवाज़ के लिए इंटरनेट चाहिए। कृपया टाइप करें।")
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        Msg("Please allow the microphone to talk to Saathi.", "साथी से बात करने के लिए माइक की अनुमति दें।")
                    else -> Msg("Voice input failed (code $error). Type your message instead.", "आवाज़ काम नहीं की (कोड $error)। कृपया टाइप करें।")
                }
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        listening = true
        r.startListening(i)
    }

    fun stopListening() {
        recognizer?.let {
            try { it.stopListening(); it.cancel(); it.destroy() } catch (e: Exception) { /* already released */ }
        }
        recognizer = null
        listening = false
    }

    fun shutdown() {
        stopListening()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        /** Makes text read naturally: "₹3,000" -> "3000 rupees", "••3109" -> "ending 3109", "%" -> "percent". */
        fun forSpeech(text: String, lang: Lang): String {
            val hi = lang == Lang.HI
            var t = text
            t = Regex("(\\d),(?=\\d)").replace(t, "$1")
            t = Regex("(\\d),(?=\\d)").replace(t, "$1")
            t = Regex("₹\\s?(\\d+)").replace(t, if (hi) "$1 रुपये" else "$1 rupees")
            t = t.replace("••", if (hi) " आखिरी अंक " else " ending ")
            t = t.replace("%", if (hi) " प्रतिशत" else " percent")
            t = t.replace("·", ",").replace("→", ",").replace("#SH-", if (hi) "टिकट " else "ticket ")
            return t
        }
    }
}
