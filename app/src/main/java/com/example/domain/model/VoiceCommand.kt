package com.example.domain.model

sealed class VoiceCommand {
    // Timer Commands
    data class StartCountdown(val durationMillis: Long) : VoiceCommand()
    object StartStopwatch : VoiceCommand()
    data class StartInterval(
        val workMillis: Long,
        val restMillis: Long,
        val rounds: Int
    ) : VoiceCommand()

    // Control Commands
    object Pause : VoiceCommand()
    object Resume : VoiceCommand()
    object Reset : VoiceCommand()
    object Stop : VoiceCommand()
    object Lap : VoiceCommand()

    // Dynamic Adjustment
    data class AddTime(val millis: Long) : VoiceCommand()
    data class SubtractTime(val millis: Long) : VoiceCommand()

    // Query
    object QueryStatus : VoiceCommand()

    // Quick Presets (voice-triggered)
    data class QuickPreset(val durationMillis: Long) : VoiceCommand()

    // Unrecognized
    data class Unknown(val rawText: String) : VoiceCommand()
}
