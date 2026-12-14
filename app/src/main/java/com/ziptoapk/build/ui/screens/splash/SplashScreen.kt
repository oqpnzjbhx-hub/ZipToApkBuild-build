package com.ziptoapk.build.ui.screens.splash

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var startAnim by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.55f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 180f),
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(900),
        label = "alpha"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        delay(2400)
        onFinished()
    }

    WarriorBackground(intensity = 1.2f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("👑", fontSize = 56.sp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "محارب",
                color = TextPrimary,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "ZIP To APK BUILD",
                color = Primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Real GitHub Actions • Warrior Edition",
                color = TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(48.dp))
            LuxuryLoadingIndicator(size = 44.dp)
        }
    }
}
