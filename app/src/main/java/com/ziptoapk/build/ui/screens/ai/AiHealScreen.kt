package com.ziptoapk.build.ui.screens.ai

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.data.ai.AiHealService
import com.ziptoapk.build.data.security.SecureStorage
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.launch
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHealScreen(
    logExcerpt: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val secure = remember { SecureStorage(context) }
    val ai = remember { AiHealService(secure) }
    val scope = rememberCoroutineScope()

    var result by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun runAnalysis() {
        scope.launch {
            loading = true
            error = null
            result = null
            ai.analyzeLog(logExcerpt)
                .onSuccess { result = it }
                .onFailure { error = it.message }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        if (secure.getAiApiKey().isNullOrBlank()) {
            error = "Configure AI API Key in Settings first."
        } else {
            runAnalysis()
        }
    }

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Auto-Heal", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    if (result != null) {
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("ai_heal", result))
                        }) {
                            Icon(Icons.Default.ContentCopy, null, tint = TextSecondary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent.copy(0.9f))
            )
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoFixHigh, null, tint = Accent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("محارب AI Auto-Heal", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Analyzes build errors and suggests precise fixes", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (loading) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LuxuryLoadingIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Analyzing logs with AI…", color = TextSecondary)
                    }
                }
            }

            if (error != null) {
                Text(error!!, color = Error)
                GlowButton(
                    text = "Retry / Configure",
                    onClick = { runAnalysis() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (result != null) {
                GlassCard {
                    SelectionContainer {
                        Text(
                            text = result!!,
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
}
