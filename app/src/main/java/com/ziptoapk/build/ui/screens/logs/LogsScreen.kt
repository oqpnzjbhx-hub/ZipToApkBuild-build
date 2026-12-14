package com.ziptoapk.build.ui.screens.logs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ziptoapk.build.data.repository.GitHubRepository
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.util.zip.ZipInputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    owner: String,
    repo: String,
    runId: Long,
    onBack: () -> Unit,
    onAiHeal: (String) -> Unit
) {
    val context = LocalContext.current
    val githubRepo = remember { GitHubRepository(context) }

    var logText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    LaunchedEffect(runId) {
        loading = true
        githubRepo.downloadLogs(owner, repo, runId)
            .onSuccess { zipPath ->
                logText = withContext(Dispatchers.IO) { extractLogText(File(zipPath)) }
                loading = false
            }
            .onFailure {
                error = it.message
                loading = false
            }
    }

    val displayText = remember(logText, searchQuery) {
        val raw = logText ?: ""
        if (searchQuery.isBlank()) raw
        else raw.lines().filter { it.contains(searchQuery, ignoreCase = true) }.joinToString("\n")
    }

    WarriorBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("محارب • Logs", color = TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showSearch = !showSearch }) {
                            Icon(Icons.Default.Search, null, tint = TextSecondary)
                        }
                        IconButton(onClick = {
                            logText?.let { text ->
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("build_logs", text))
                            }
                        }) {
                            Icon(Icons.Default.ContentCopy, null, tint = TextSecondary)
                        }
                        IconButton(onClick = {
                            val excerpt = (logText ?: "").takeLast(8000)
                            onAiHeal(excerpt)
                        }) {
                            Icon(Icons.Default.AutoFixHigh, null, tint = Accent)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Background.copy(0.55f))
                )
            },
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                ErrorBanner(
                    message = error,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )

                if (showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter logs…", color = TextMuted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Primary,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = Primary
                        )
                    )
                }

                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LuxuryLoadingIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Downloading & extracting logs…", color = TextSecondary)
                        }
                    }
                    else -> {
                        SelectionContainer {
                            val scroll = rememberScrollState()
                            val hScroll = rememberScrollState()
                            Text(
                                text = buildAnnotatedString {
                                    displayText.lines().forEach { line ->
                                        val lower = line.lowercase()
                                        val style = when {
                                            "error" in lower || "failed" in lower ||
                                                    "exception" in lower || "failure" in lower ->
                                                SpanStyle(color = Error)
                                            "warning" in lower || "warn" in lower ->
                                                SpanStyle(color = Warning)
                                            "success" in lower || "built" in lower ->
                                                SpanStyle(color = Success)
                                            else -> SpanStyle(color = TextSecondary)
                                        }
                                        withStyle(style) { append(line) }
                                        append("\n")
                                    }
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(hScroll)
                                    .verticalScroll(scroll)
                                    .padding(12.dp)
                                    .background(BackgroundDeep.copy(alpha = 0.65f))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun extractLogText(zipFile: File): String {
    val sb = StringBuilder()
    try {
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".txt")) {
                    sb.appendLine("===== ${entry.name} =====")
                    val bytes = zis.readBytes()
                    sb.appendLine(String(bytes))
                    sb.appendLine()
                }
                entry = zis.nextEntry
            }
        }
    } catch (e: Exception) {
        sb.append("Failed to extract logs: ${e.message}")
    }
    return if (sb.isBlank()) "No log content found inside the archive." else sb.toString()
}
