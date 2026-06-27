package com.example.presentation.timer

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.IronClockApp
import com.example.domain.model.TimerState
import com.example.presentation.timer.components.ControlButtons
import com.example.presentation.timer.components.GiantTimerDisplay
import com.example.presentation.timer.components.ListeningIndicator
import com.example.presentation.timer.components.QuickPresetRow
import com.example.service.TimerForegroundService

@Composable
fun TimerScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as IronClockApp
    val viewModel: TimerViewModel = viewModel(factory = TimerViewModel.Factory(app))
    
    val state by viewModel.timerState.collectAsStateWithLifecycle()
    
    val isListening by app.container.voiceEngine.isListening.collectAsStateWithLifecycle()
    val partialText by app.container.voiceEngine.partialText.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF000000)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { /* TODO */ }) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White
                )
            }
            Text(
                text = "IRONCLOCK",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
            IconButton(onClick = { /* TODO */ }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More",
                    tint = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        // Mode Indicator
        val modeText = when (state) {
            is TimerState.Running -> if ((state as TimerState.Running).isCountdown) "COUNTDOWN TIMER" else "STOPWATCH"
            is TimerState.Paused -> "PAUSED"
            is TimerState.Finished -> "FINISHED"
            is TimerState.Idle -> "TIMER READY"
        }

        Text(
            text = modeText,
            color = Color(0xFF9E9E9E),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.4.sp
        )

        Spacer(modifier = Modifier.weight(1f))
        
        val (timeMillis, isCountdown) = when (val s = state) {
            is TimerState.Running -> if (s.isCountdown) s.remainingMillis to true else s.elapsedMillis to false
            is TimerState.Paused -> if (s.mode == com.example.domain.model.TimerMode.COUNTDOWN) s.remainingMillis to true else s.elapsedMillis to false
            is TimerState.Finished -> s.totalElapsed to false
            is TimerState.Idle -> 0L to true // Display 00:00 initially
        }

        GiantTimerDisplay(
            timeMillis = timeMillis,
            isCountdown = isCountdown,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        QuickPresetRow()

        Spacer(modifier = Modifier.weight(1f))
        
        ListeningIndicator(
            isListening = isListening,
            hasPartialSpeech = partialText.isNotEmpty(),
            partialText = partialText,
            onManualToggle = {
                if (isListening) {
                    app.container.voiceEngine.pauseListening()
                } else {
                    app.container.voiceEngine.resumeListening()
                }
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        // Control Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            ControlButtons(
                onPause = {
                    val intent = Intent(context, TimerForegroundService::class.java).apply {
                        action = TimerForegroundService.ACTION_PAUSE
                    }
                    context.startService(intent)
                },
                onStop = {
                    val intent = Intent(context, TimerForegroundService::class.java).apply {
                        action = TimerForegroundService.ACTION_STOP_TIMER
                    }
                    context.startService(intent)
                },
                onReset = {
                    val intent = Intent(context, TimerForegroundService::class.java).apply {
                        action = TimerForegroundService.ACTION_STOP_TIMER
                    }
                    context.startService(intent)
                }
            )

            // Voice Command Feedback
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D0D0D))
                    .padding(vertical = 16.dp, horizontal = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF4CAF7D), androidx.compose.foundation.shape.CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "\"Timer started for 5 minutes\"",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
