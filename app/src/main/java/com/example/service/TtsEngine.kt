package com.example.service

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale

class TtsEngine (
    private val context: Context,
    private val prefsRepository: com.example.domain.repository.PreferencesRepository
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            isInitialized = true
        }
    }

    fun speak(text: String) {
        if (!isInitialized) return
        
        val isEnabled = runBlocking { prefsRepository.getPreferences().first().ttsEnabled }
        if (!isEnabled) return
        
        val speechRate = runBlocking { prefsRepository.getPreferences().first().ttsSpeechRate }
        tts?.setSpeechRate(speechRate)
        
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
