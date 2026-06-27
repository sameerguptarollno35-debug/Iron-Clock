package com.example.domain.model

data class TimerSession(
    val id: Long = 0,
    val mode: TimerMode,
    val durationMillis: Long,
    val completedAt: Long,
    val wasCompleted: Boolean,
    val intervalWorkMillis: Long = 0,
    val intervalRestMillis: Long = 0,
    val intervalRounds: Int = 0
)
