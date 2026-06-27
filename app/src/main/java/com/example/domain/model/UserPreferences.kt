package com.example.domain.model

data class UserPreferences(
    val isDarkMode: Boolean = true,
    val ttsEnabled: Boolean = true,
    val ttsSpeechRate: Float = 1.0f,          // 0.5f to 2.0f
    val hapticEnabled: Boolean = true,
    val countdownAlertSeconds: List<Int> = listOf(30, 10, 5, 3, 2, 1),
    val listeningMode: ListeningMode = ListeningMode.AUTO_RESUME,
    val keepScreenOn: Boolean = true,
    val notificationActionsEnabled: Boolean = true,
    val finishSoundEnabled: Boolean = true,
    val quickPresets: List<Long> = listOf(30_000, 60_000, 90_000, 120_000, 180_000, 300_000),
    val onboardingCompleted: Boolean = false
)

enum class ListeningMode {
    MANUAL,       // User must tap mic button each time
    AUTO_RESUME,  // Automatically restarts listening after each command (recommended)
    CONTINUOUS    // Always listening (higher battery use)
}
