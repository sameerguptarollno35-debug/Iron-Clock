package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import com.example.IronClockApp
import com.example.domain.model.TimerState
import com.example.domain.model.VoiceCommand
import com.example.domain.repository.PreferencesRepository
import com.example.util.HapticManager
import com.example.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class TimerForegroundService : Service() {

    lateinit var timerEngine: TimerEngine
    lateinit var voiceEngine: VoiceEngine
    lateinit var ttsEngine: TtsEngine
    lateinit var notificationHelper: NotificationHelper
    lateinit var hapticManager: HapticManager
    lateinit var serviceState: ServiceState
    lateinit var prefs: PreferencesRepository

    private val wakeLock by lazy {
        (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IronClock::TimerWakeLock")
    }

    companion object {
        const val ACTION_START_SERVICE = "ACTION_START_SERVICE"
        const val ACTION_STOP_SERVICE = "ACTION_STOP_SERVICE"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP_TIMER = "ACTION_STOP_TIMER"
        const val ACTION_ADD_30S = "ACTION_ADD_30S"
        const val CHANNEL_ID = "IRONCLOCK_TIMER_CHANNEL"
        const val NOTIFICATION_ID = 1001
    }

    override fun onCreate() {
        super.onCreate()
        val appContainer = (application as IronClockApp).container
        timerEngine = appContainer.timerEngine
        voiceEngine = appContainer.voiceEngine
        ttsEngine = appContainer.ttsEngine
        notificationHelper = appContainer.notificationHelper
        hapticManager = appContainer.hapticManager
        serviceState = appContainer.serviceState
        prefs = appContainer.preferencesRepository
        
        acquireWakeLock()
        observeTimerState()
        observeVoiceCommands()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SERVICE -> startForegroundWithNotification()
            ACTION_PAUSE -> timerEngine.pause().also { announceState() }
            ACTION_RESUME -> timerEngine.resume().also { announceState() }
            ACTION_STOP_TIMER -> {
                timerEngine.stop()
                stopSelf()
            }
            ACTION_ADD_30S -> timerEngine.adjustTime(30_000L)
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        val notification = notificationHelper.buildIdleNotification()
        startForeground(NOTIFICATION_ID, notification)
        voiceEngine.startListening()
    }

    private fun observeTimerState() {
        serviceScope.launch {
            timerEngine.state.collect { state ->
                serviceState.update(state)
                notificationHelper.updateNotification(state, NOTIFICATION_ID)
                handleCountdownAlerts(state)
            }
        }
    }

    private fun observeVoiceCommands() {
        serviceScope.launch {
            voiceEngine.commands.collect { command ->
                handleCommand(command)
            }
        }
    }

    private fun handleCommand(command: VoiceCommand) {
        when (command) {
            is VoiceCommand.StartCountdown -> {
                timerEngine.startCountdown(command.durationMillis)
                ttsEngine.speak("Starting timer")
                hapticManager.confirmHaptic()
            }
            is VoiceCommand.StartStopwatch -> {
                timerEngine.startStopwatch()
                ttsEngine.speak("Stopwatch started")
                hapticManager.confirmHaptic()
            }
            is VoiceCommand.StartInterval -> {
                timerEngine.startInterval(command.workMillis, command.restMillis, command.rounds)
                ttsEngine.speak("Starting ${command.rounds} rounds")
                hapticManager.confirmHaptic()
            }
            is VoiceCommand.Pause -> {
                timerEngine.pause()
                ttsEngine.speak("Paused")
                hapticManager.lightHaptic()
            }
            is VoiceCommand.Resume -> {
                timerEngine.resume()
                ttsEngine.speak("Resumed")
                hapticManager.lightHaptic()
            }
            is VoiceCommand.Stop -> {
                timerEngine.stop()
                ttsEngine.speak("Timer stopped")
                hapticManager.errorHaptic()
            }
            is VoiceCommand.Reset -> {
                timerEngine.reset()
                ttsEngine.speak("Reset")
                hapticManager.lightHaptic()
            }
            is VoiceCommand.AddTime -> {
                timerEngine.adjustTime(command.millis)
                ttsEngine.speak("Adding time")
            }
            is VoiceCommand.SubtractTime -> {
                timerEngine.adjustTime(-command.millis)
                ttsEngine.speak("Removing time")
            }
            is VoiceCommand.QueryStatus -> announceState()
            is VoiceCommand.Unknown -> {
                ttsEngine.speak("Sorry, I didn't catch that")
                hapticManager.errorHaptic()
            }
            else -> {}
        }
    }

    private fun handleCountdownAlerts(state: TimerState) {
        if (state !is TimerState.Running || !state.isCountdown) return
        val remainingSecs = (state.remainingMillis / 1000).toInt()
        val alertSeconds = runBlocking { prefs.getPreferences().first().countdownAlertSeconds }

        if (remainingSecs in alertSeconds) {
            when {
                remainingSecs <= 5 -> ttsEngine.speak(remainingSecs.toString())
                remainingSecs == 10 -> ttsEngine.speak("10 seconds")
                remainingSecs == 30 -> ttsEngine.speak("30 seconds remaining")
            }
            hapticManager.countdownHaptic()
        }

        if (state.remainingMillis <= 0) {
            ttsEngine.speak("Time's up!")
            hapticManager.finishHaptic()
        }
    }

    private fun announceState() {
        when (val state = timerEngine.state.value) {
            is TimerState.Running -> {
                if (state.isCountdown) {
                    ttsEngine.speak("${TimeFormatter.format(state.remainingMillis)} remaining")
                } else {
                    ttsEngine.speak("${TimeFormatter.format(state.elapsedMillis)} elapsed")
                }
            }
            is TimerState.Paused -> ttsEngine.speak("Timer paused, ${TimeFormatter.format(state.remainingMillis)} remaining")
            is TimerState.Idle -> ttsEngine.speak("No timer running")
            else -> {}
        }
    }

    private fun acquireWakeLock() {
        if (!wakeLock.isHeld) wakeLock.acquire(10 * 60 * 1000L) // 10 minutes max
    }

    private fun releaseWakeLock() {
        if (wakeLock.isHeld) wakeLock.release()
    }

    override fun onDestroy() {
        super.onDestroy()
        timerEngine.stop()
        voiceEngine.shutdown()
        ttsEngine.shutdown()
        releaseWakeLock()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
}
