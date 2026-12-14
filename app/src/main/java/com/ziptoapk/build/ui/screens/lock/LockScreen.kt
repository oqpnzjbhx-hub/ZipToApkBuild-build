package com.ziptoapk.build.ui.screens.lock

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.ziptoapk.build.R
import com.ziptoapk.build.data.security.AppLockManager
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.theme.*

@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val lockManager = AppLockManager(context)

    fun tryUnlock() {
        val activity = context as? FragmentActivity
        if (activity != null) {
            lockManager.authenticate(
                activity = activity,
                title = context.getString(R.string.lock_title),
                subtitle = context.getString(R.string.lock_subtitle),
                onSuccess = onUnlocked,
                onError = { }
            )
        } else {
            onUnlocked()
        }
    }

    LaunchedEffect(Unit) { tryUnlock() }

    WarriorBackground(intensity = 1.15f, showLion = true) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👑", fontSize = 40.sp)
                Spacer(Modifier.height(8.dp))
                Icon(Icons.Default.Lock, null, tint = Primary, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(20.dp))
                Text(
                    stringResource(R.string.lock_title),
                    color = TextPrimary,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.lock_subtitle), color = TextSecondary)
                Spacer(Modifier.height(36.dp))
                GlowButton(text = "Unlock / فتح القفل", onClick = { tryUnlock() })
            }
        }
    }
}
