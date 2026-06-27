package com.example.di

import android.content.Context
import com.example.data.repository.PreferencesRepositoryImpl
import com.example.domain.repository.PreferencesRepository
import com.example.service.NotificationHelper
import com.example.service.ServiceState
import com.example.service.TimerEngine
import com.example.service.TtsEngine
import com.example.service.VoiceEngine
import com.example.util.HapticManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(private val context: Context) {
    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepositoryImpl(context)
    }
    
    val serviceState: ServiceState by lazy {
        ServiceState()
    }
    
    val timerEngine: TimerEngine by lazy {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        TimerEngine(
            scope = scope,
            onTick = { _, _ -> },
            onFinish = { }
        )
    }
    
    val ttsEngine: TtsEngine by lazy {
        TtsEngine(context, preferencesRepository)
    }
    
    val voiceEngine: VoiceEngine by lazy {
        VoiceEngine(context, preferencesRepository)
    }
    
    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(context)
    }
    
    val hapticManager: HapticManager by lazy {
        HapticManager(context)
    }
}
