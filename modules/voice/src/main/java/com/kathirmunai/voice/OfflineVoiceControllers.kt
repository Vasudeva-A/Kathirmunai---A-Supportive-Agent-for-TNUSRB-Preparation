package com.kathirmunai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Offline-first Android TextToSpeech wrapper (0 MB APK bloat).
 * Speaks Tamil ("ta-IN") or English ("en-IN") using on-device voice engines.
 */
class OfflineTtsController(
    context: Context,
    private val onStatusChange: (isReady: Boolean, supportsTamil: Boolean) -> Unit = { _, _ -> }
) {
    private var tts: TextToSpeech? = null
    private var ready: Boolean = false
    private var tamilAvailable: Boolean = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = (status == TextToSpeech.SUCCESS)
            if (ready) {
                val res = tts?.isLanguageAvailable(Locale("ta", "IN")) ?: TextToSpeech.LANG_MISSING_DATA
                tamilAvailable = res >= TextToSpeech.LANG_AVAILABLE
            }
            onStatusChange(ready, tamilAvailable)
        }
    }

    fun speak(text: String, isTamil: Boolean): Boolean {
        val engine = tts ?: return false
        if (!ready || text.isBlank()) return false
        val targetLocale = if (isTamil && tamilAvailable) Locale("ta", "IN") else Locale("en", "IN")
        engine.language = targetLocale
        val rc = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "km-${System.currentTimeMillis()}")
        return rc == TextToSpeech.SUCCESS
    }

    fun stop() {
        tts?.stop()
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

/**
 * Offline-preferring Android SpeechRecognizer wrapper (0 MB APK bloat).
 * Caller MUST request runtime RECORD_AUDIO permission only when the user taps the mic button.
 */
class OfflineSttController(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(isTamil: Boolean) {
        if (!isAvailable()) {
            onError("Speech recognition unavailable on this device")
            return
        }
        stop()
        val sr = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() = onListeningChanged(false)
            override fun onError(error: Int) {
                onListeningChanged(false)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Offline language pack missing"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    else -> "Voice recognition error ($error)"
                }
                onError(msg)
            }
            override fun onResults(results: Bundle?) {
                onListeningChanged(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) onResult(text)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isTamil) "ta-IN" else "en-IN")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        sr.startListening(intent)
    }

    fun stop() {
        recognizer?.stopListening()
        recognizer?.destroy()
        recognizer = null
        onListeningChanged(false)
    }
}
