package com.example.service

import android.os.SystemClock
import com.example.domain.model.IntervalPhase
import com.example.domain.model.TimerMode
import com.example.domain.model.TimerState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TimerEngine(
    private val scope: CoroutineScope,
    private val onTick: (remainingMillis: Long, elapsedMillis: Long) -> Unit,
    private val onFinish: () -> Unit,
    private val onIntervalSwitch: (phase: IntervalPhase, remaining: Int) -> Unit = { _, _ -> }
) {
    private val TICK_INTERVAL_MS = 100L  // 100ms precision

    private var timerJob: Job? = null
    private var _state = MutableStateFlow<TimerState>(TimerState.Idle)
    val state: StateFlow<TimerState> = _state.asStateFlow()

    // Countdown
    fun startCountdown(durationMillis: Long) {
        timerJob?.cancel()
        val endTime = SystemClock.elapsedRealtime() + durationMillis
        timerJob = scope.launch {
            while (isActive) {
                val remaining = endTime - SystemClock.elapsedRealtime()
                val elapsed = durationMillis - remaining
                if (remaining <= 0) {
                    _state.value = TimerState.Finished(TimerMode.COUNTDOWN, durationMillis)
                    onFinish()
                    break
                }
                _state.value = TimerState.Running(
                    mode = TimerMode.COUNTDOWN,
                    totalMillis = durationMillis,
                    remainingMillis = remaining.coerceAtLeast(0),
                    elapsedMillis = elapsed,
                    isCountdown = true
                )
                onTick(remaining, elapsed)
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    // Stopwatch
    fun startStopwatch() {
        timerJob?.cancel()
        val startTime = SystemClock.elapsedRealtime()
        timerJob = scope.launch {
            while (isActive) {
                val elapsed = SystemClock.elapsedRealtime() - startTime
                _state.value = TimerState.Running(
                    mode = TimerMode.STOPWATCH,
                    totalMillis = 0,
                    remainingMillis = elapsed,
                    elapsedMillis = elapsed,
                    isCountdown = false
                )
                onTick(0, elapsed)
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    // HIIT Interval Timer
    fun startInterval(workMillis: Long, restMillis: Long, rounds: Int) {
        timerJob?.cancel()
        timerJob = scope.launch {
            for (round in 1..rounds) {
                // WORK phase
                _state.value = (_state.value as? TimerState.Running)?.copy(
                    currentInterval = round,
                    totalIntervals = rounds,
                    currentPhase = IntervalPhase.WORK
                ) ?: TimerState.Running(
                    mode = TimerMode.INTERVAL,
                    totalMillis = workMillis,
                    remainingMillis = workMillis,
                    elapsedMillis = 0L,
                    isCountdown = true,
                    currentInterval = round,
                    totalIntervals = rounds,
                    currentPhase = IntervalPhase.WORK
                )
                onIntervalSwitch(IntervalPhase.WORK, rounds - round + 1)
                runPhase(workMillis)
                if (!isActive) return@launch

                // REST phase (skip after last round)
                if (round < rounds) {
                    onIntervalSwitch(IntervalPhase.REST, rounds - round)
                    runPhase(restMillis)
                    if (!isActive) return@launch
                }
            }
            _state.value = TimerState.Finished(TimerMode.INTERVAL, workMillis * rounds)
            onFinish()
        }
    }

    private suspend fun runPhase(durationMillis: Long) {
        val endTime = SystemClock.elapsedRealtime() + durationMillis
        while (currentCoroutineContext().isActive) {
            val remaining = endTime - SystemClock.elapsedRealtime()
            if (remaining <= 0) break
            onTick(remaining, durationMillis - remaining)
            delay(TICK_INTERVAL_MS)
        }
    }

    fun pause(): Long {
        timerJob?.cancel()
        return when (val s = _state.value) {
            is TimerState.Running -> {
                _state.value = TimerState.Paused(s.mode, s.remainingMillis, s.elapsedMillis)
                s.remainingMillis
            }
            else -> 0L
        }
    }

    fun resume() {
        val paused = _state.value as? TimerState.Paused ?: return
        when (paused.mode) {
            TimerMode.COUNTDOWN -> startCountdown(paused.remainingMillis)
            TimerMode.STOPWATCH -> startStopwatch()
            TimerMode.INTERVAL -> { /* Re-entry handled by service */ }
        }
    }

    fun adjustTime(deltaMillis: Long) {
        val running = _state.value as? TimerState.Running ?: return
        if (!running.isCountdown) return
        val newRemaining = (running.remainingMillis + deltaMillis).coerceAtLeast(1000L)
        startCountdown(newRemaining)
    }

    fun reset() {
        timerJob?.cancel()
        _state.value = TimerState.Idle
    }

    fun stop() {
        timerJob?.cancel()
        _state.value = TimerState.Idle
    }
}
