package cz.pronounce

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Wraps Android's built-in speech recognizer (set to Czech) and text-to-speech.
 * Must be created and used on the main thread.
 */
class Speech(private val context: Context) : RecognitionListener, TextToSpeech.OnInitListener {

    var listening by mutableStateOf(false)
        private set
    var ttsReady by mutableStateOf(false)
        private set
    /** True once the TTS engine has finished starting, so "no voice" isn't shown while it loads. */
    var ttsChecked by mutableStateOf(false)
        private set
    /** Microphone level 0..1, for the little meter while listening. */
    var level by mutableFloatStateOf(0f)
        private set

    val recognitionAvailable: Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    private val recognizer: SpeechRecognizer? =
        if (recognitionAvailable) SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(this)
        } else null

    private val tts = TextToSpeech(context, this)

    private var onResult: ((List<String>, FloatArray?) -> Unit)? = null
    /** Latest live guess while speaking. Kept because a badly-said word often ends in "no match". */
    private var lastPartial: String? = null
    private var onFail: ((String) -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private var utteranceId = 0
    private val doneCallbacks = mutableMapOf<String, () -> Unit>()

    override fun onInit(status: Int) {
        ttsChecked = true
        if (status != TextToSpeech.SUCCESS) return
        val r = tts.setLanguage(Locale("cs", "CZ"))
        ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) = finish(id)
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) = finish(id)
            override fun onStop(id: String?, interrupted: Boolean) = finish(id)
        })
    }

    private fun finish(id: String?) {
        // TTS callbacks come on a background thread.
        main.post { id?.let { doneCallbacks.remove(it)?.invoke() } }
    }

    /** Speaks [text] in Czech; [onDone] runs on the main thread when it finishes (or right away if there's no voice). */
    fun say(text: String, slow: Boolean = false, onDone: (() -> Unit)? = null) {
        if (!ttsReady) { onDone?.invoke(); return }
        doneCallbacks.clear()
        tts.setSpeechRate(if (slow) 0.5f else 0.9f)
        val id = "u${utteranceId++}"
        onDone?.let { doneCallbacks[id] = it }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    /** Says both words of a minimal pair with a short gap, to hear the difference. */
    fun sayPair(a: String, b: String) {
        if (!ttsReady) return
        doneCallbacks.clear()
        tts.setSpeechRate(0.8f)
        tts.speak(a, TextToSpeech.QUEUE_FLUSH, null, "u${utteranceId++}")
        tts.playSilentUtterance(700, TextToSpeech.QUEUE_ADD, "u${utteranceId++}")
        tts.speak(b, TextToSpeech.QUEUE_ADD, null, "u${utteranceId++}")
    }

    fun stopSpeaking() {
        doneCallbacks.clear()
        if (ttsReady) tts.stop()
    }

    /** Listens for speech. [language] is a BCP-47 tag: Czech by default, "en-US" for answering in English. */
    fun listen(onResult: (List<String>, FloatArray?) -> Unit, onFail: (String) -> Unit, language: String = "cs-CZ") {
        val rec = recognizer ?: return onFail("No speech recognizer on this device. Install or enable the Google app.")
        stopSpeaking()
        this.onResult = onResult
        this.onFail = onFail
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        lastPartial = null
        listening = true
        rec.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun release() {
        recognizer?.destroy()
        tts.shutdown()
    }

    // --- RecognitionListener ---

    override fun onResults(results: Bundle?) {
        listening = false
        level = 0f
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            .filter { it.isNotBlank() }
        val conf = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
        if (matches.isEmpty()) onResult?.invoke(listOfNotNull(lastPartial), null)
        else onResult?.invoke(matches, conf)
    }

    override fun onError(error: Int) {
        listening = false
        level = 0f
        when (error) {
            // Nothing matched a Czech word: that's a (bad) result, not a failure.
            SpeechRecognizer.ERROR_NO_MATCH -> onResult?.invoke(listOfNotNull(lastPartial), null)
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> onFail?.invoke("Didn't hear anything. Tap the mic and speak right away.")
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                onFail?.invoke("Network problem. Czech recognition may need internet unless the offline Czech pack is installed.")
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> onFail?.invoke("Microphone permission is needed.")
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                onFail?.invoke("Czech recognition isn't available. Add Czech in Google app → Settings → Voice → Languages.")
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> onFail?.invoke("Recognizer is busy, try again in a second.")
            else -> onFail?.invoke("Speech recognition error ($error). Try again.")
        }
    }

    override fun onRmsChanged(rmsdB: Float) {
        level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
    }

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: Bundle?) {
        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull { it.isNotBlank() }
            ?.let { lastPartial = it }
    }
    override fun onEvent(eventType: Int, params: Bundle?) {}
}
