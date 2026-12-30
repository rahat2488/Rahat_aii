package com.example.data.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import com.example.data.model.VocabAccent
import java.util.Locale

class VocabSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var isInitializing = false
    private var pendingSpeak: Pair<String, VocabAccent>? = null

    fun speak(text: String, accent: VocabAccent) {
        if (!isReady) {
            pendingSpeak = text to accent
            ensureInitialized()
            return
        }
        val engine = tts ?: return
        speakInternal(engine, text, accent)
    }

    private fun ensureInitialized() {
        if (tts != null || isInitializing) return
        isInitializing = true
        tts = TextToSpeech(appContext) { status ->
            isInitializing = false
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                val queued = pendingSpeak
                pendingSpeak = null
                val engine = tts
                if (queued != null && engine != null) {
                    speakInternal(engine, queued.first, queued.second)
                }
            } else {
                pendingSpeak = null
            }
        }
    }

    private fun speakInternal(engine: TextToSpeech, text: String, accent: VocabAccent) {
        val locale = if (accent == VocabAccent.UK) Locale.UK else Locale.US
        engine.language = locale
        // Speak primary English phrase cleanly (before any em-dash definition)
        val cleanPhrase = text.substringBefore("—").substringBefore("=").trim()
        engine.speak(cleanPhrase.ifBlank { text }, TextToSpeech.QUEUE_FLUSH, null, "vocab_${System.currentTimeMillis()}")
    }

    fun release() {
        pendingSpeak = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
        isInitializing = false
    }
}
