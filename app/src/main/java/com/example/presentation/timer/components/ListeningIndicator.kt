package com.example.presentation.timer.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import com.example.presentation.common.theme.IronClockColors

@Composable
fun ListeningIndicator(
    isListening: Boolean,
    hasPartialSpeech: Boolean,
    partialText: String,
    onManualToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isListening) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(Color(0xFF4CAF7D).copy(alpha = 0.2f), CircleShape)
                        .blur(24.dp)
                )
            }
            
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(if (isListening) Color(0xFF4CAF7D) else Color(0xFF444444))
                    .clickable { onManualToggle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Microphone",
                    tint = Color.Black,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        AnimatedContent(
            targetState = when {
                hasPartialSpeech -> "HEARING YOU..."
                isListening -> "LISTENING..."
                else -> "TAP TO SPEAK"
            },
            label = "statusLabel"
        ) { label ->
            Text(
                text = label,
                color = if (isListening || hasPartialSpeech) Color(0xFF4CAF7D) else Color.White.copy(alpha = 0.4f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.4.sp
            )
        }

        if (partialText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "\"$partialText\"",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 12.sp,
                fontStyle = FontStyle.Italic,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
