package com.example.data.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import com.example.data.model.VocabAccent
import java.util.Locale

class VocabSpeaker(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
        }
    }

    fun speak(text: String, accent: VocabAccent) {
        val engine = tts ?: return
        if (!isReady) return
        val locale = if (accent == VocabAccent.UK) Locale.UK else Locale.US
        engine.language = locale
        // Speak primary English phrase cleanly (before any em-dash definition)
        val cleanPhrase = text.substringBefore("—").substringBefore("=").trim()
        engine.speak(cleanPhrase.ifBlank { text }, TextToSpeech.QUEUE_FLUSH, null, "vocab_${System.currentTimeMillis()}")
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
