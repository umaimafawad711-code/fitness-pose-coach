package com.umaimafawad711.fitnessposecoach.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.util.Log
import com.umaimafawad711.fitnessposecoach.analysis.CoachCue
import com.umaimafawad711.fitnessposecoach.analysis.CoachScript
import com.umaimafawad711.fitnessposecoach.analysis.ExerciseType
import com.umaimafawad711.fitnessposecoach.analysis.Feedback
import com.umaimafawad711.fitnessposecoach.analysis.Severity
import java.util.Locale

/**
 * Minimal coach: a brief start line, the rep count, and short form corrections. Nothing else.
 * Public methods are synchronized: they are called from both the main and the analysis thread.
 */
class VoiceCoach(context: Context) {

    private var tts: TextToSpeech? = null

    @Volatile
    private var ready = false

    @Volatile
    var enabled = true

    /** One-word phase cues ("Down", "Up") are off by default: they are irritating on every rep. */
    @Volatile
    var cuesEnabled = false

    private val lastSpokenAt = HashMap<String, Long>()
    private var lastCueAt = 0L
    private var lastCorrectionAt = 0L
    private var lastHoldAnnounced = 0

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            if (status != TextToSpeech.SUCCESS || engine == null) {
                Log.w(TAG, "TTS init failed: $status")
                return@TextToSpeech
            }
            val result = engine.setLanguage(Locale.US)
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            // Missing voice data: stay silent, on-screen text still works.
            ready = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    /** Session start or countdown: interrupts anything being said. */
    @Synchronized
    fun speakInstruction(text: String) {
        if (!canSpeak() || text.isBlank()) return
        lastHoldAnnounced = 0
        speak(text, TextToSpeech.QUEUE_FLUSH, "instr")
    }

    /** Rep count, always queued so it is never lost. Fast exercises count every 5th rep. */
    @Synchronized
    fun announceRep(count: Int, exercise: ExerciseType) {
        if (!canSpeak()) return
        if (exercise.isRhythmic && count % RHYTHMIC_COUNT_EVERY != 0) return
        speak(count.toString(), TextToSpeech.QUEUE_ADD, "rep$count")
    }

    /** Plank: called every frame with the seconds held; speaks only on every 10th second. */
    @Synchronized
    fun announceHold(seconds: Int) {
        if (!canSpeak() || seconds == lastHoldAnnounced) return
        val line = CoachScript.holdLine(seconds) ?: return
        lastHoldAnnounced = seconds
        speak(line, TextToSpeech.QUEUE_ADD, "hold$seconds")
    }

    /** Disabled unless [cuesEnabled]; even then only during the first reps of a set. */
    @Synchronized
    fun speakCue(exercise: ExerciseType, cue: CoachCue, repIndex: Int) {
        if (!cuesEnabled || repIndex >= CUE_GUIDED_REPS) return
        val line = CoachScript.line(exercise, cue) ?: return
        if (!canSpeak() || isBusy()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastCueAt < CUE_GAP_MS) return
        lastCueAt = now
        speak(line, TextToSpeech.QUEUE_ADD, "cue")
    }

    /**
     * Form errors only, as 1 to 3 words ("Knees out"). Each sentence has a long cooldown so a
     * persistent fault is not nagged; warnings never talk over a rep count, errors wait their turn.
     */
    @Synchronized
    fun speakFeedback(feedback: Feedback) {
        if (!canSpeak() || feedback.severity == Severity.INFO) return
        val text = CoachScript.correction(feedback)
        val isError = feedback.severity == Severity.ERROR
        val now = SystemClock.elapsedRealtime()
        if (now - lastCorrectionAt < CORRECTION_GAP_MS) return
        if (spokenRecently(text, if (isError) ERROR_SAME_MS else WARNING_SAME_MS, now)) return
        if (!isError && isBusy()) return

        lastCorrectionAt = now
        speak(text, TextToSpeech.QUEUE_ADD, "fix")
    }

    /** Cuts off speech immediately, e.g. when the user pauses or cancels. */
    @Synchronized
    fun stopSpeaking() {
        tts?.stop()
    }

    @Synchronized
    fun shutdown() {
        ready = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun canSpeak() = enabled && ready

    private fun isBusy() = tts?.isSpeaking == true

    private fun spokenRecently(text: String, windowMs: Long, now: Long): Boolean {
        val last = lastSpokenAt[text] ?: return false
        return now - last < windowMs
    }

    private fun speak(text: String, queueMode: Int, id: String) {
        lastSpokenAt[text] = SystemClock.elapsedRealtime()
        tts?.speak(text, queueMode, null, id)
    }

    private companion object {
        const val TAG = "VoiceCoach"
        const val RHYTHMIC_COUNT_EVERY = 5
        const val CUE_GUIDED_REPS = 2
        const val CUE_GAP_MS = 1_500L
        const val CORRECTION_GAP_MS = 4_000L
        const val WARNING_SAME_MS = 10_000L
        const val ERROR_SAME_MS = 8_000L
    }
}
