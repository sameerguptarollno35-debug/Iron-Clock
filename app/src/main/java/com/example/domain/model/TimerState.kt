package com.example.domain.model

sealed class TimerState {
    object Idle : TimerState()
    data class Running(
        val mode: TimerMode,
        val totalMillis: Long,       // Original duration (0 for stopwatch)
        val remainingMillis: Long,   // For countdown; elapsed for stopwatch
        val elapsedMillis: Long,
        val isCountdown: Boolean,
        val currentInterval: Int = 0,      // For HIIT
        val totalIntervals: Int = 0,       // For HIIT
        val currentPhase: IntervalPhase = IntervalPhase.WORK  // For HIIT
    ) : TimerState()
    data class Paused(
        val mode: TimerMode,
        val remainingMillis: Long,
        val elapsedMillis: Long
    ) : TimerState()
    data class Finished(
        val mode: TimerMode,
        val totalElapsed: Long
    ) : TimerState()
}

enum class TimerMode { COUNTDOWN, STOPWATCH, INTERVAL }
enum class IntervalPhase { WORK, REST }
