package com.ziptoapk.build.ui.screens.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.R
import com.ziptoapk.build.data.model.LocalProject
import com.ziptoapk.build.data.model.WorkflowRun
import com.ziptoapk.build.data.repository.GitHubRepository
import com.ziptoapk.build.data.repository.ProjectRepository
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.StatusBadge
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    projectId: String,
    onBack: () -> Unit,
    onLinkRepo: () -> Unit,
    onMonitorBuild: (owner: String, repo: String, runId: Long) -> Unit,
    onViewLogs: (owner: String, repo: String, runId: Long) -> Unit,
    onDeleted: () -> Unit
) {
    val context = LocalContext.current
    val projectRepo = remember { ProjectRepository(context) }
    val githubRepo = remember { GitHubRepository(context) }
    val scope = rememberCoroutineScope()

    var project by remember { mutableStateOf(projectRepo.getProject(projectId)) }
    var recentRuns by remember { mutableStateOf<List<WorkflowRun>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var triggering by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun refresh() {
        project = projectRepo.getProject(projectId)
        val full = project?.repoFullName
        if (full != null) {
            loading = true
            scope.launch {
                val parts = full.split("/")
                githubRepo.getLatestRuns(parts[0], parts[1], project?.branch)
                    .onSuccess { recentRuns = it.take(10) }
                    .onFailure { error = it.message }
                loading = false
            }
        }
    }

    LaunchedEffect(projectId) { refresh() }

    if (project == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Project not found", color = Error)
        }
        return
    }

    val p = project!!

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p.name, color = TextPrimary, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, null, tint = Error)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Info card
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Status", color = TextSecondary)
                        StatusBadge(p.lastStatus, p.lastConclusion)
                    }
                    InfoRow("ZIP", p.zipFileName)
                    InfoRow("Size", formatBytes(p.zipSizeBytes))
                    InfoRow("Uploaded", formatDate(p.uploadedAt))
                    if (p.repoFullName != null) {
                        InfoRow("Repository", p.repoFullName)
                        InfoRow("Branch", p.branch ?: "-")
                    }
                    if (p.lastBuildDurationMs != null) {
                        InfoRow("Last duration", formatDuration(p.lastBuildDurationMs))
                    }
                }
            }

            if (p.repoFullName == null) {
                GlowButton(
                    text = "Link GitHub Repository",
                    onClick = onLinkRepo,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                GlowButton(
                    text = if (triggering) "Starting…" else stringResource(R.string.start_build),
                    onClick = {
                        scope.launch {
                            triggering = true
                            error = null
                            val parts = p.repoFullName.split("/")
                            // Default workflow file name – user can change later
                            githubRepo.triggerBuild(parts[0], parts[1], "android.yml", p.branch ?: "main")
                                .onSuccess {
                                    // Wait a moment then fetch latest run
                                    kotlinx.coroutines.delay(2500)
                                    githubRepo.getLatestRuns(parts[0], parts[1], p.branch)
                                        .onSuccess { runs ->
                                            val latest = runs.firstOrNull()
                                            if (latest != null) {
                                                projectRepo.updateBuildInfo(
                                                    p.id, latest.id, latest.status, latest.conclusion
                                                )
                                                onMonitorBuild(parts[0], parts[1], latest.id)
                                            }
                                            refresh()
                                        }
                                }
                                .onFailure { error = it.message }
                            triggering = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !triggering
                )

                TextButton(onClick = onLinkRepo) {
                    Icon(Icons.Default.Link, null, tint = Primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Change repository / branch", color = Primary)
                }
            }

            ErrorBanner(message = error)

            // Build history
            if (recentRuns.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Build History", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
                recentRuns.forEach { run ->
                    GlassCard(onClick = {
                        val parts = p.repoFullName!!.split("/")
                        if (run.status == "completed") {
                            onViewLogs(parts[0], parts[1], run.id)
                        } else {
                            onMonitorBuild(parts[0], parts[1], run.id)
                        }
                    }) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(run.name ?: "Run #${run.id}", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(run.createdAt.take(19).replace('T', ' '), color = TextMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            StatusBadge(run.status, run.conclusion)
                        }
                    }
                }
            } else if (loading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LuxuryLoadingIndicator(size = 36.dp)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Project") },
            text = { Text("This will permanently delete the project and its local ZIP.") },
            confirmButton = {
                TextButton(onClick = {
                    projectRepo.deleteProject(projectId)
                    showDeleteConfirm = false
                    onDeleted()
                }) { Text("Delete", color = Error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            },
            containerColor = SurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}

}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = TextPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

private fun formatBytes(b: Long) = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "%.1f KB".format(b / 1024.0)
    else -> "%.2f MB".format(b / (1024.0 * 1024))
}

private fun formatDate(ts: Long) =
    SimpleDateFormat("dd MMM yyyy  HH:mm", Locale.getDefault()).format(Date(ts))

private fun formatDuration(ms: Long): String {
    val s = ms / 1000
    return if (s < 60) "${s}s" else "${s / 60}m ${s % 60}s"
}
