package com.ziptoapk.build.ui.screens.apk

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ziptoapk.build.data.repository.GitHubRepository
import com.ziptoapk.build.data.repository.ProjectRepository
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class ApkItem(
    val file: File,
    val name: String,
    val size: Long,
    val lastModified: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApkLibraryScreen(
    owner: String? = null,
    repo: String? = null,
    runId: Long? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val projectRepo = remember { ProjectRepository(context) }
    val githubRepo = remember { GitHubRepository(context) }
    val scope = rememberCoroutineScope()

    var apks by remember { mutableStateOf<List<ApkItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun loadLocal() {
        val dir = projectRepo.getApkDir()
        apks = dir.listFiles()
            ?.filter { it.extension.equals("apk", true) || it.extension.equals("zip", true) }
            ?.map {
                ApkItem(it, it.name, it.length(), it.lastModified())
            }
            ?.sortedByDescending { it.lastModified }
            ?: emptyList()
    }

    LaunchedEffect(Unit) {
        loadLocal()
        // If coming from a successful build, auto-download artifacts
        if (owner != null && repo != null && runId != null) {
            downloading = true
            githubRepo.listArtifacts(owner, repo, runId)
                .onSuccess { artifacts ->
                    artifacts.forEach { art ->
                        val target = File(projectRepo.getApkDir(), "${art.name}_${art.id}.zip")
                        githubRepo.downloadArtifact(owner, repo, art.id, target)
                            .onSuccess {
                                message = "Downloaded: ${art.name}"
                            }
                    }
                    loadLocal()
                }
                .onFailure { message = it.message }
            downloading = false
        }
    }

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APK Library", color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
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
        ) {
            if (downloading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LuxuryLoadingIndicator(size = 28.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Downloading artifacts from GitHub…", color = TextSecondary)
                }
                Spacer(Modifier.height(16.dp))
            }

            message?.let {
                Text(it, color = Success, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
            }

            if (apks.isEmpty() && !downloading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Android, null, tint = TextMuted, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No APKs yet", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Successful builds will appear here", color = TextSecondary)
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(apks) { item ->
                        GlassCard {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Android, null, tint = Accent)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(item.name, color = TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1)
                                    Text(
                                        "${formatBytes(item.size)}  •  ${formatDate(item.lastModified)}",
                                        color = TextMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                IconButton(onClick = {
                                    shareFile(context, item.file)
                                }) {
                                    Icon(Icons.Default.Share, null, tint = Primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

}

private fun shareFile(context: android.content.Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share APK"))
    } catch (e: Exception) {
        Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun formatBytes(b: Long) = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.1f KB".format(b / 1024.0)
    else -> "%.2f MB".format(b / (1024.0 * 1024))
}

private fun formatDate(ts: Long) =
    SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(ts))
