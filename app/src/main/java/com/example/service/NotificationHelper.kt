package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.domain.model.TimerState
import com.example.presentation.MainActivity
import com.example.util.TimeFormatter

class NotificationHelper (
    private val context: Context
) {
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TimerForegroundService.CHANNEL_ID,
                "Timer Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active timer status and controls"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun buildIdleNotification(): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(context, TimerForegroundService.CHANNEL_ID)
            .setContentTitle("IronClock")
            .setContentText("Tap to speak")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    fun updateNotification(state: TimerState, notificationId: Int) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(context, TimerForegroundService.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)

        when (state) {
            is TimerState.Running -> {
                builder.setContentTitle("IronClock")
                val time = if (state.isCountdown) state.remainingMillis else state.elapsedMillis
                val prefix = if (state.isCountdown) "Countdown: " else "Stopwatch: "
                val suffix = if (state.isCountdown) " remaining" else " elapsed"
                builder.setContentText(prefix + TimeFormatter.format(time) + suffix)
                
                builder.addAction(
                    0, 
                    "Pause", 
                    getServicePendingIntent(TimerForegroundService.ACTION_PAUSE)
                )
                builder.addAction(
                    0, 
                    "Stop", 
                    getServicePendingIntent(TimerForegroundService.ACTION_STOP_TIMER)
                )
            }
            is TimerState.Paused -> {
                builder.setContentTitle("IronClock (Paused)")
                builder.setContentText(TimeFormatter.format(state.remainingMillis) + " remaining")
                builder.addAction(
                    0, 
                    "Resume", 
                    getServicePendingIntent(TimerForegroundService.ACTION_RESUME)
                )
                builder.addAction(
                    0, 
                    "Stop", 
                    getServicePendingIntent(TimerForegroundService.ACTION_STOP_TIMER)
                )
            }
            is TimerState.Finished -> {
                builder.setContentTitle("IronClock ✅")
                builder.setContentText("Timer complete!")
                builder.setOngoing(false)
            }
            is TimerState.Idle -> {
                builder.setContentTitle("IronClock")
                builder.setContentText("Tap to speak")
            }
        }

        notificationManager.notify(notificationId, builder.build())
    }

    private fun getServicePendingIntent(action: String): PendingIntent {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(context, action.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE)
    }
}
