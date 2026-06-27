package com.example.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.presentation.timer.TimerScreen

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    TimerScreen(modifier = modifier)
}
