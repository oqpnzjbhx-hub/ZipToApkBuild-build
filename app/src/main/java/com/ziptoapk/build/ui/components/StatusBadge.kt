package com.ziptoapk.build.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ziptoapk.build.ui.theme.*

@Composable
fun StatusBadge(
    status: String?,
    conclusion: String? = null
) {
    val (label, color) = when {
        status == "queued" -> "Queued" to Info
        status == "in_progress" || status == "waiting" -> "In Progress" to Primary
        status == "completed" && conclusion == "success" -> "Success" to Success
        status == "completed" && conclusion == "failure" -> "Failed" to Error
        status == "completed" && conclusion == "cancelled" -> "Cancelled" to Warning
        status == "completed" && conclusion == "timed_out" -> "Timed Out" to Error
        else -> (status ?: "Unknown") to TextMuted
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
