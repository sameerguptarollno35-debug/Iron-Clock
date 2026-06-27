package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.domain.model.VoiceCommand
import com.example.domain.repository.PreferencesRepository
import com.example.util.VoiceCommandParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceEngine (
    private val context: Context,
    private val prefsRepository: PreferencesRepository
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private val _commands = MutableSharedFlow<VoiceCommand>()
    val commands: SharedFlow<VoiceCommand> = _commands.asSharedFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private var shouldAutoRestart = true
    private var restartJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun startListening() {
        shouldAutoRestart = true
        initRecognizer()
        beginListeningCycle()
    }

    private fun initRecognizer() {
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(createListener())
        }
    }

    private fun createIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)  // CRITICAL: offline mode
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 300L)
    }

    private fun beginListeningCycle() {
        speechRecognizer?.startListening(createIntent())
        _isListening.value = true
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { _isListening.value = true }
        override fun onBeginningOfSpeech() { }
        override fun onRmsChanged(rmsdB: Float) { }
        override fun onBufferReceived(buffer: ByteArray?) { }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            _partialText.value = partial ?: ""
        }

        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull() ?: return
            _partialText.value = ""
            scope.launch { _commands.emit(VoiceCommandParser.parse(text)) }
            scheduleAutoRestart()
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _partialText.value = ""
            if (shouldAutoRestart && error != SpeechRecognizer.ERROR_CLIENT) {
                scheduleAutoRestart(delayMs = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 500L
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1500L
                    else -> 1000L
                })
            }
        }

        override fun onEndOfSpeech() { _isListening.value = false }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun scheduleAutoRestart(delayMs: Long = 300L) {
        restartJob?.cancel()
        restartJob = scope.launch {
            delay(delayMs)
            if (shouldAutoRestart) {
                initRecognizer()
                beginListeningCycle()
            }
        }
    }

    fun pauseListening() {
        shouldAutoRestart = false
        speechRecognizer?.stopListening()
        _isListening.value = false
    }

    fun resumeListening() {
        startListening()
    }

    fun shutdown() {
        shouldAutoRestart = false
        restartJob?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        _isListening.value = false
    }
}
