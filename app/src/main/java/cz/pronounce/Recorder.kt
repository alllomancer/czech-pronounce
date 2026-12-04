package cz.pronounce

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * Records one attempt to a file and plays it back, for "hear yourself vs native".
 *
 * Recording ends by itself shortly after you stop speaking, so you don't have to
 * race a fixed timer. If no voice is heard at all, that's reported rather than
 * playing back silence.
 */
class Recorder(private val context: Context) {
    var recording by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var hasRecording by mutableStateOf(false)
        private set
    /** Microphone level 0..1 while recording, for a live meter. */
    var level by mutableFloatStateOf(0f)
        private set

    private val file = File(context.cacheDir, "attempt.m4a")
    private val handler = Handler(Looper.getMainLooper())
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var poll: Runnable? = null
    private var onStopped: ((ok: Boolean, heardVoice: Boolean) -> Unit)? = null
    private var heardVoice = false

    /**
     * Starts recording. Stops after [endSilenceMs] of quiet once you've spoken,
     * after [WAIT_FOR_VOICE_MS] if you never start, or at [maxMs] regardless.
     * Returns false if the microphone couldn't start.
     */
    fun start(maxMs: Long, endSilenceMs: Long, onStopped: (ok: Boolean, heardVoice: Boolean) -> Unit): Boolean {
        stopPlayback()
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44_100)
            r.setAudioEncodingBitRate(96_000)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
        } catch (e: Exception) {
            r.release()
            return false
        }
        recorder = r
        recording = true
        hasRecording = false
        heardVoice = false
        level = 0f
        this.onStopped = onStopped

        val startedAt = SystemClock.elapsedRealtime()
        var lastLoudAt = 0L
        r.maxAmplitude // resets the peak counter
        poll = object : Runnable {
            override fun run() {
                val rec = recorder ?: return
                val amp = runCatching { rec.maxAmplitude }.getOrDefault(0)
                level = (amp / 12_000f).coerceIn(0f, 1f)
                val now = SystemClock.elapsedRealtime()
                val elapsed = now - startedAt
                // Ignore the first moment: it often holds the click of the tap itself.
                if (elapsed > IGNORE_START_MS && amp > VOICE_AMPLITUDE) {
                    heardVoice = true
                    lastLoudAt = now
                }
                val done = (heardVoice && now - lastLoudAt > endSilenceMs) ||
                    (!heardVoice && elapsed > WAIT_FOR_VOICE_MS) ||
                    elapsed > maxMs
                if (done) stop() else handler.postDelayed(this, POLL_MS)
            }
        }.also { handler.postDelayed(it, POLL_MS) }
        return true
    }

    fun stop() {
        val r = recorder ?: return
        poll?.let(handler::removeCallbacks)
        recorder = null
        recording = false
        level = 0f
        // stop() throws if almost nothing was recorded.
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        hasRecording = ok && heardVoice
        val cb = onStopped
        onStopped = null
        cb?.invoke(ok, heardVoice)
    }

    fun play(onDone: () -> Unit = {}) {
        if (!hasRecording) return onDone()
        stopPlayback()
        val p = MediaPlayer()
        try {
            p.setDataSource(file.absolutePath)
            p.setOnCompletionListener {
                playing = false
                it.release()
                if (player === it) player = null
                onDone()
            }
            p.prepare()
            p.start()
            player = p
            playing = true
        } catch (e: Exception) {
            p.release()
            playing = false
            onDone()
        }
    }

    fun stopPlayback() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        playing = false
    }

    /** A new word: the old recording no longer applies. */
    fun clear() {
        if (recording) {
            onStopped = null
            stop()
        }
        stopPlayback()
        hasRecording = false
    }

    fun release() {
        poll?.let(handler::removeCallbacks)
        recorder?.let { runCatching { it.stop() }; it.release() }
        recorder = null
        stopPlayback()
    }

    private companion object {
        const val POLL_MS = 100L
        const val IGNORE_START_MS = 300L
        const val WAIT_FOR_VOICE_MS = 5_000L
        /** Peak amplitude (0..32767) that counts as speech rather than room noise. */
        const val VOICE_AMPLITUDE = 2_000
    }
}
