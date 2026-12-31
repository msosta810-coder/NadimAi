package com.example.device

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"
private const val PRIMARY_AR_LOCALE = "ar-EG"
private const val FALLBACK_AR_LOCALE = "ar"

private const val FULL_LISTEN_WINDOW_MS = 10_000L
private const val SILENCE_AFTER_SPEECH_MS = 500L     // 0.5s silence triggers immediate execution
private const val STALL_FORCE_EXECUTE_MS = 1_000L    // > 1.0s after first word -> show "بنفذ..." and execute
private const val TICKER_INTERVAL_MS = 100L          // Crisp 100ms reaction loop
private const val RESTART_DELAY_MS = 160L
private const val MAX_FAST_ERRORS_BEFORE_BACKOFF = 6

sealed interface SpeechOutcome {
    /** Any recognized speech text — displayed immediately in the input box and executed directly */
    data class ExecuteDirect(val text: String, val instantMatched: Boolean = false) : SpeechOutcome

    /** Listening session finished quietly with no speech captured */
    data object SilentFinished : SpeechOutcome

    /** Shown only when mic has NOT been verified working and a hard permission/availability error occurs */
    data class HardFailure(val message: String) : SpeechOutcome
}

class VoiceController(
    private val context: Context,
    private val onLiveTranscript: (String) -> Unit,
    private val onInstantDispatchCheck: (String) -> Boolean,
    private val onFastExecuting: () -> Unit,
    private val onSpeechOutcome: (SpeechOutcome) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false

    private var activeLocaleTag = PRIMARY_AR_LOCALE
    private var didFallbackLocale = false
    private var micVerifiedWorking = false

    // Session state for blazing-fast continuous ar-EG recognition
    private var sessionActive = false
    private var sessionStartTimeMs = 0L
    private var firstWordTimeMs = 0L
    private var lastSpeechActivityMs = 0L
    private var accumulatedText = ""
    private var currentUtterancePartial = ""
    private var hasCapturedAnyWords = false
    private var consecutiveTransientErrors = 0

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isContinuousActive = MutableStateFlow(false)
    val isContinuousActive: StateFlow<Boolean> = _isContinuousActive.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _soundLevel = MutableStateFlow(0f)
    val soundLevel: StateFlow<Float> = _soundLevel.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(10)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _activeLocale = MutableStateFlow(PRIMARY_AR_LOCALE)
    val activeLocale: StateFlow<String> = _activeLocale.asStateFlow()

    private val _voiceReplyEnabled = MutableStateFlow(true)
    val voiceReplyEnabled: StateFlow<Boolean> = _voiceReplyEnabled.asStateFlow()

    private val restartRunnable = Runnable {
        if (sessionActive && !_isSpeaking.value) {
            beginRecognitionAttempt()
        }
    }

    private val sessionTicker = object : Runnable {
        override fun run() {
            if (!sessionActive) return

            val now = System.currentTimeMillis()
            val elapsed = now - sessionStartTimeMs
            val remainingMs = (FULL_LISTEN_WINDOW_MS - elapsed).coerceAtLeast(0L)
            _remainingSeconds.value = ((remainingMs + 999L) / 1000L).toInt().coerceIn(0, 10)

            val combined = combinedTranscript()

            // Rule 4 & 5: Execute immediately on 0.5s silence OR if > 1.0s passed since first word
            if (hasCapturedAnyWords && combined.isNotBlank()) {
                val silentMs = now - lastSpeechActivityMs
                val sinceFirstWordMs = now - firstWordTimeMs
                if (silentMs >= SILENCE_AFTER_SPEECH_MS || sinceFirstWordMs >= STALL_FORCE_EXECUTE_MS) {
                    onFastExecuting()
                    finalizeSessionAndExecute(combined)
                    return
                }
            }

            // Full 10-second listening window elapsed
            if (elapsed >= FULL_LISTEN_WINDOW_MS) {
                if (combined.isNotBlank()) {
                    onFastExecuting()
                    finalizeSessionAndExecute(combined)
                } else {
                    stopSessionQuietly()
                }
                return
            }

            mainHandler.postDelayed(this, TICKER_INTERVAL_MS)
        }
    }

    init {
        initTts()
    }

    fun setMicVerifiedWorking(verified: Boolean) {
        micVerifiedWorking = verified
    }

    private fun initTts() {
        try {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val tts = textToSpeech ?: return@TextToSpeech
                    val egyptian = Locale("ar", "EG")
                    val arabic = Locale("ar")
                    val egyptResult = tts.setLanguage(egyptian)
                    if (egyptResult == TextToSpeech.LANG_MISSING_DATA ||
                        egyptResult == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        val arabicResult = tts.setLanguage(arabic)
                        if (arabicResult == TextToSpeech.LANG_MISSING_DATA ||
                            arabicResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            Log.w(TAG, "Arabic TTS voice not installed; falling back to default locale.")
                        }
                    } else {
                        runCatching {
                            tts.voices?.firstOrNull {
                                it.locale.language == "ar" && it.locale.country.equals("EG", true)
                            }?.let { tts.voice = it }
                        }
                    }
                    tts.setSpeechRate(1.05f)
                    tts.setPitch(0.98f)
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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
                    isTtsReady = true
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun toggleVoiceReply() {
        val next = !_voiceReplyEnabled.value
        _voiceReplyEnabled.value = next
        if (!next) {
            stopSpeaking()
        }
    }

    fun speak(text: String, force: Boolean = false) {
        if ((!_voiceReplyEnabled.value && !force) || text.isBlank() || !isTtsReady) return
        mainHandler.post {
            try {
                val utteranceId = UUID.randomUUID().toString()
                textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            } catch (e: Exception) {
                Log.e(TAG, "TTS speak failed", e)
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            try {
                textToSpeech?.stop()
                _isSpeaking.value = false
            } catch (e: Exception) {
                Log.e(TAG, "TTS stop failed", e)
            }
        }
    }

    private fun buildArabicSpeechIntent(localeTag: String): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            // Fast 0.5-second silence detection so Android delivers text right away
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCE_AFTER_SPEECH_MS)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCE_AFTER_SPEECH_MS)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 400L)
        }
    }

    fun startListening() {
        mainHandler.post {
            stopSpeaking()
            mainHandler.removeCallbacks(restartRunnable)
            mainHandler.removeCallbacks(sessionTicker)

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                if (!micVerifiedWorking) {
                    onSpeechOutcome(
                        SpeechOutcome.HardFailure(
                            "خدمة تحويل الصوت لنص غير متوفرة هنا — استخدم مربع الكتابة الأساسي."
                        )
                    )
                } else {
                    onSpeechOutcome(SpeechOutcome.SilentFinished)
                }
                return@post
            }

            sessionActive = true
            didFallbackLocale = false
            activeLocaleTag = PRIMARY_AR_LOCALE
            _activeLocale.value = PRIMARY_AR_LOCALE

            sessionStartTimeMs = System.currentTimeMillis()
            firstWordTimeMs = 0L
            lastSpeechActivityMs = sessionStartTimeMs
            accumulatedText = ""
            currentUtterancePartial = ""
            hasCapturedAnyWords = false
            consecutiveTransientErrors = 0

            _partialText.value = ""
            _remainingSeconds.value = 10
            _isContinuousActive.value = true
            _isListening.value = true
            _soundLevel.value = 0.22f

            mainHandler.postDelayed(sessionTicker, TICKER_INTERVAL_MS)
            beginRecognitionAttempt()
        }
    }

    private fun beginRecognitionAttempt() {
        if (!sessionActive) return

        destroyRecognizerOnly()

        try {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createRecognitionListener())
            }
            _isListening.value = true
            _soundLevel.value = maxOf(_soundLevel.value, 0.16f)
            speechRecognizer?.startListening(buildArabicSpeechIntent(activeLocaleTag))
        } catch (e: Exception) {
            Log.w(TAG, "SpeechRecognizer start attempt exception", e)
            scheduleSeamlessRestart()
        }
    }

    fun stopListening() {
        mainHandler.post {
            if (!sessionActive && !_isListening.value) return@post
            val text = combinedTranscript()
            if (text.isNotBlank()) {
                onFastExecuting()
                finalizeSessionAndExecute(text)
            } else {
                stopSessionQuietly()
            }
        }
    }

    private fun finalizeSessionAndExecute(text: String, instantMatched: Boolean = false) {
        val clean = text.trim()
        sessionActive = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.removeCallbacks(sessionTicker)
        destroyRecognizerOnly()

        _isListening.value = false
        _isContinuousActive.value = false
        _soundLevel.value = 0f
        _partialText.value = clean
        accumulatedText = ""
        currentUtterancePartial = ""
        hasCapturedAnyWords = false
        firstWordTimeMs = 0L

        if (clean.isNotEmpty()) {
            onLiveTranscript(clean)
            if (!instantMatched) {
                onSpeechOutcome(SpeechOutcome.ExecuteDirect(clean, instantMatched = false))
            }
        } else {
            onSpeechOutcome(SpeechOutcome.SilentFinished)
        }
    }

    private fun stopSessionQuietly() {
        sessionActive = false
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.removeCallbacks(sessionTicker)
        destroyRecognizerOnly()

        _isListening.value = false
        _isContinuousActive.value = false
        _soundLevel.value = 0f
        accumulatedText = ""
        currentUtterancePartial = ""
        hasCapturedAnyWords = false
        firstWordTimeMs = 0L
        onSpeechOutcome(SpeechOutcome.SilentFinished)
    }

    private fun scheduleSeamlessRestart() {
        if (!sessionActive) return
        val now = System.currentTimeMillis()
        val elapsed = now - sessionStartTimeMs
        val combined = combinedTranscript()

        if (hasCapturedAnyWords && combined.isNotBlank()) {
            if (now - lastSpeechActivityMs >= SILENCE_AFTER_SPEECH_MS ||
                now - firstWordTimeMs >= STALL_FORCE_EXECUTE_MS
            ) {
                onFastExecuting()
                finalizeSessionAndExecute(combined)
                return
            }
        }

        if (elapsed >= FULL_LISTEN_WINDOW_MS) {
            if (combined.isNotBlank()) {
                onFastExecuting()
                finalizeSessionAndExecute(combined)
            } else {
                stopSessionQuietly()
            }
            return
        }

        mainHandler.removeCallbacks(restartRunnable)
        val delay = if (consecutiveTransientErrors >= MAX_FAST_ERRORS_BEFORE_BACKOFF) {
            450L
        } else {
            RESTART_DELAY_MS
        }
        _isListening.value = true
        _isContinuousActive.value = true
        mainHandler.postDelayed(restartRunnable, delay)
    }

    private fun commitPartialIntoAccumulated() {
        val part = currentUtterancePartial.trim()
        if (part.isNotEmpty()) {
            accumulatedText = if (accumulatedText.isBlank()) part else "$accumulatedText $part"
            currentUtterancePartial = ""
            onLiveTranscript(accumulatedText)
            _partialText.value = accumulatedText
        }
    }

    private fun combinedTranscript(): String {
        return listOf(accumulatedText.trim(), currentUtterancePartial.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .trim()
    }

    private fun handleIncomingWords(fullText: String, isFinal: Boolean) {
        val now = System.currentTimeMillis()
        if (!hasCapturedAnyWords) {
            firstWordTimeMs = now
        }
        hasCapturedAnyWords = true
        lastSpeechActivityMs = now
        _partialText.value = fullText
        onLiveTranscript(fullText)

        // Rule 1 & 3: If an instant direct command ("افتح واتساب", etc.) appears even in partial results, execute IMMEDIATELY!
        if (onInstantDispatchCheck(fullText)) {
            finalizeSessionAndExecute(fullText, instantMatched = true)
            return
        }

        if (isFinal) {
            onFastExecuting()
            finalizeSessionAndExecute(fullText, instantMatched = false)
        }
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            consecutiveTransientErrors = 0
            _isListening.value = true
            _soundLevel.value = maxOf(_soundLevel.value, 0.2f)
        }

        override fun onBeginningOfSpeech() {
            consecutiveTransientErrors = 0
            _isListening.value = true
            _soundLevel.value = 0.42f
        }

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
            _soundLevel.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            commitPartialIntoAccumulated()
            val combined = combinedTranscript()
            if (combined.isNotBlank()) {
                // Execute immediately when speech stops — don't stall waiting for anything else!
                onFastExecuting()
                finalizeSessionAndExecute(combined)
            }
        }

        override fun onError(error: Int) {
            if (!sessionActive) return

            Log.d(TAG, "SpeechRecognizer onError code=$error")

            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS && !micVerifiedWorking) {
                sessionActive = false
                mainHandler.removeCallbacks(restartRunnable)
                mainHandler.removeCallbacks(sessionTicker)
                destroyRecognizerOnly()
                _isListening.value = false
                _isContinuousActive.value = false
                _soundLevel.value = 0f
                onSpeechOutcome(
                    SpeechOutcome.HardFailure("يرجى السماح بصلاحية الميكروفون أو اكتب طلبك بالأسفل.")
                )
                return
            }

            if ((error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                    error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE) &&
                !didFallbackLocale
            ) {
                didFallbackLocale = true
                activeLocaleTag = FALLBACK_AR_LOCALE
                _activeLocale.value = FALLBACK_AR_LOCALE
                scheduleSeamlessRestart()
                return
            }

            commitPartialIntoAccumulated()

            val combined = combinedTranscript()
            if (combined.isNotBlank()) {
                // Any words captured before error -> execute immediately!
                onFastExecuting()
                finalizeSessionAndExecute(combined)
                return
            }

            consecutiveTransientErrors++
            scheduleSeamlessRestart()
        }

        override fun onResults(results: Bundle?) {
            if (!sessionActive) return
            consecutiveTransientErrors = 0

            val recognized = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()

            if (recognized.isNotEmpty()) {
                currentUtterancePartial = ""
                accumulatedText = if (accumulatedText.isBlank()) recognized else "$accumulatedText $recognized"
                handleIncomingWords(accumulatedText.trim(), isFinal = true)
                return
            }

            commitPartialIntoAccumulated()
            val combined = combinedTranscript()
            if (combined.isNotBlank()) {
                handleIncomingWords(combined, isFinal = true)
            } else {
                scheduleSeamlessRestart()
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!sessionActive) return
            val text = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (text.isNotEmpty()) {
                currentUtterancePartial = text
                handleIncomingWords(combinedTranscript(), isFinal = false)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun destroyRecognizerOnly() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (e: Exception) {
            Log.w(TAG, "Error destroying SpeechRecognizer", e)
        }
    }

    fun release() {
        mainHandler.post {
            sessionActive = false
            mainHandler.removeCallbacks(restartRunnable)
            mainHandler.removeCallbacks(sessionTicker)
            destroyRecognizerOnly()
            try {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
                textToSpeech = null
            } catch (e: Exception) {
                Log.w(TAG, "Error shutting down TextToSpeech", e)
            }
        }
    }
}
