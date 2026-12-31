package com.example.voice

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
import android.util.Log
import java.util.Locale

private const val TAG = "RamuVoiceWake"

sealed interface WakeParseResult {
    data object NoWake : WakeParseResult
    data object WakeOnly : WakeParseResult
    data class WakeWithQuery(val query: String) : WakeParseResult
}

/**
 * Parses SpeechRecognizer candidates for "Ramu Ai" wake phrases in English, Bengali, or Banglish.
 */
fun parseRamuWakePhrase(candidates: List<String>): WakeParseResult {
    val wakeRegex = Regex(
        pattern = "^(?:hey|hi|hello|ok|okay|হেই|ওকে|হ্যালো)?\\s*(?:ramu\\s*a\\.?\\s*i\\.?|ramu|রামু\\s*এ\\.?\\s*আই\\.?|রামু|রামো)[,\\s:!?.—-]*(.*)$",
        option = RegexOption.IGNORE_CASE,
    )
    for (raw in candidates) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) continue

        val direct = wakeRegex.find(trimmed)
        if (direct != null) {
            val remainder = direct.groupValues.getOrNull(1)?.trim().orEmpty()
            return if (remainder.length >= 2) {
                WakeParseResult.WakeWithQuery(remainder)
            } else {
                WakeParseResult.WakeOnly
            }
        }

        // Also catch "Ramu Ai" anywhere inside a short utterance
        val lower = trimmed.lowercase()
        val markers = listOf("ramu ai", "ramu a.i", "রামু এআই", "রামু এ আই")
        for (marker in markers) {
            val idx = lower.indexOf(marker)
            if (idx >= 0) {
                val after = trimmed.substring(idx + marker.length).trim(' ', ',', ':', '!', '?', '.', '—', '-')
                return if (after.length >= 2) {
                    WakeParseResult.WakeWithQuery(after)
                } else {
                    WakeParseResult.WakeOnly
                }
            }
        }
    }
    return WakeParseResult.NoWake
}

/**
 * Main-thread SpeechRecognizer + TextToSpeech controller for hands-free "Ramu Ai" across all tabs.
 * Automatically pauses listening while speaking or backgrounded so it never loops or wastes battery.
 */
class RamuVoiceWakeController(
    context: Context,
    private val onWakeOnly: () -> Unit,
    private val onWakeQuery: (String) -> Unit,
    private val onSpeakingStateChanged: (Boolean) -> Unit,
    private val onUnavailable: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var wakeEnabled = false
    private var isForeground = false
    private var awaitingDirectQuestion = false
    private var isPausedForSpeech = false
    private var isListening = false
    private var currentLanguageTag = "en-US"
    private var unavailableNotified = false

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onSpeakingStateChanged(true) }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                onSpeakingStateChanged(false)
                                isPausedForSpeech = false
                                scheduleRestart(delayMs = 500L)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                onSpeakingStateChanged(false)
                                isPausedForSpeech = false
                                scheduleRestart(delayMs = 700L)
                            }
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TTS", e)
        }
    }

    fun updateState(enabled: Boolean, foreground: Boolean, isBengali: Boolean) {
        mainHandler.post {
            wakeEnabled = enabled
            isForeground = foreground
            currentLanguageTag = if (isBengali) "bn-BD" else "en-US"

            if (shouldListen()) {
                startListeningInternal()
            } else if (!awaitingDirectQuestion) {
                stopListeningInternal()
            }
        }
    }

    fun startDirectQuestionCapture(isBengali: Boolean) {
        mainHandler.post {
            currentLanguageTag = if (isBengali) "bn-BD" else "en-US"
            stopSpeakingInternal()
            awaitingDirectQuestion = true
            isPausedForSpeech = false
            startListeningInternal()
        }
    }

    fun cancelDirectQuestionCapture() {
        mainHandler.post {
            awaitingDirectQuestion = false
            if (!shouldListen()) {
                stopListeningInternal()
            }
        }
    }

    fun speak(text: String) {
        mainHandler.post {
            val cleaned = text
                .replace(Regex("```[\\s\\S]*?```"), " ")
                .replace(Regex("[#>*_~`]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.isEmpty() || !ttsReady) return@post

            isPausedForSpeech = true
            stopListeningInternal()
            val hasBengali = cleaned.any { it in '\u0980'..'\u09FF' }
            val locale = if (hasBengali) Locale.forLanguageTag("bn-BD") else Locale.US
            val res = tts?.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.US
            }
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "ramu_voice_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
            isPausedForSpeech = false
            scheduleRestart(delayMs = 450L)
        }
    }

    private fun stopSpeakingInternal() {
        tts?.stop()
        onSpeakingStateChanged(false)
    }

    private fun shouldListen(): Boolean {
        return isForeground && !isPausedForSpeech && (wakeEnabled || awaitingDirectQuestion)
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            if (!unavailableNotified) {
                unavailableNotified = true
                onUnavailable()
            }
            return null
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        isListening = false
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        val delay = when (error) {
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                            -> 1600L
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                            -> 1400L
                            else -> 550L
                        }
                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            awaitingDirectQuestion = false
                            return
                        }
                        if (awaitingDirectQuestion && error == SpeechRecognizer.ERROR_NO_MATCH) {
                            // Keep waiting smoothly for user's spoken question.
                            scheduleRestart(delayMs = 400L)
                        } else {
                            scheduleRestart(delayMs = delay)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            .orEmpty()
                        handleRecognitionMatches(matches)
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
        }
        return recognizer
    }

    private fun handleRecognitionMatches(matches: List<String>) {
        if (matches.isEmpty()) {
            scheduleRestart(delayMs = 450L)
            return
        }
        if (awaitingDirectQuestion) {
            val best = matches.first().trim()
            awaitingDirectQuestion = false
            if (best.isNotEmpty()) {
                val parsed = parseRamuWakePhrase(matches)
                val query = when (parsed) {
                    is WakeParseResult.WakeWithQuery -> parsed.query
                    WakeParseResult.WakeOnly -> ""
                    WakeParseResult.NoWake -> best
                }
                if (query.isNotEmpty()) {
                    isPausedForSpeech = true
                    onWakeQuery(query)
                } else {
                    onWakeOnly()
                }
                return
            }
        }

        when (val parsed = parseRamuWakePhrase(matches)) {
            is WakeParseResult.WakeWithQuery -> {
                isPausedForSpeech = true
                onWakeQuery(parsed.query)
            }
            WakeParseResult.WakeOnly -> {
                onWakeOnly()
            }
            WakeParseResult.NoWake -> {
                scheduleRestart(delayMs = 400L)
            }
        }
    }

    private fun startListeningInternal() {
        if (isListening || isPausedForSpeech) return
        val rec = ensureRecognizer() ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguageTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }
        try {
            isListening = true
            rec.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            Log.e(TAG, "startListening failed", e)
            scheduleRestart(delayMs = 1000L)
        }
    }

    private fun stopListeningInternal() {
        mainHandler.removeCallbacks(restartRunnable)
        isListening = false
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    private val restartRunnable = Runnable {
        if (shouldListen()) {
            startListeningInternal()
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        if (shouldListen()) {
            mainHandler.postDelayed(restartRunnable, delayMs)
        }
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        wakeEnabled = false
        awaitingDirectQuestion = false
        isListening = false
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
