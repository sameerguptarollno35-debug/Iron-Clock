package com.example.presentation.timer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QuickPresetRow(
    modifier: Modifier = Modifier
) {
    val presets = listOf("30s", "1m", "1.5m", "2m", "5m")
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        items(presets) { preset ->
            val isSelected = preset == "1m" // static selection for visual demo
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1A1A1A))
                    .border(
                        1.dp, 
                        if (isSelected) Color(0xFFFFB340).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.1f), 
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = preset,
                    color = if (isSelected) Color(0xFFFFB340) else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
