package com.example.presentation.timer.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.presentation.common.theme.IronClockColors
import com.example.util.TimeFormatter

@Composable
fun GiantTimerDisplay(
    timeMillis: Long,
    isCountdown: Boolean,
    modifier: Modifier = Modifier
) {
    val formattedTime = remember(timeMillis) { TimeFormatter.format(timeMillis) }
    val textColor by animateColorAsState(
        targetValue = when {
            isCountdown && timeMillis < 10_000L && timeMillis > 0 -> IronClockColors.TimerRed
            isCountdown && timeMillis < 30_000L && timeMillis > 0 -> IronClockColors.TimerAmber
            !isCountdown && timeMillis > 0 -> IronClockColors.TimerGreen
            else -> IronClockColors.TimerAmber
        },
        animationSpec = tween(300),
        label = "textColor"
    )

    // Pulse animation for final 5 seconds
    val scale by animateFloatAsState(
        targetValue = if (isCountdown && timeMillis < 5_000L && timeMillis > 0) 1.04f else 1f,
        animationSpec = if (isCountdown && timeMillis < 5_000L && timeMillis > 0) {
            infiniteRepeatable(tween(400), RepeatMode.Reverse)
        } else {
            tween(200)
        },
        label = "scale"
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        Text(
            text = formattedTime,
            color = textColor,
            fontSize = 110.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-4).sp,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .align(Alignment.Center)
        )
    }
}
