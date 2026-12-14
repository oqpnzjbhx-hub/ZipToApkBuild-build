package com.ziptoapk.build.ui.screens.build

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.R
import com.ziptoapk.build.data.model.WorkflowRun
import com.ziptoapk.build.data.repository.GitHubRepository
import com.ziptoapk.build.ui.components.*
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildMonitorScreen(
    owner: String,
    repo: String,
    runId: Long,
    onBack: () -> Unit,
    onViewLogs: (Long) -> Unit,
    onDownloadArtifacts: (Long) -> Unit
) {
    val context = LocalContext.current
    val repository = remember { GitHubRepository(context) }
    val scope = rememberCoroutineScope()

    var currentRun by remember { mutableStateOf<WorkflowRun?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isCancelling by remember { mutableStateOf(false) }
    var elapsed by remember { mutableStateOf(0) }

    LaunchedEffect(runId) {
        repository.observeRun(owner, repo, runId)
            .catch { e -> error = e.message }
            .collect { run -> currentRun = run }
    }

    // Simple elapsed timer while running
    LaunchedEffect(currentRun?.status) {
        elapsed = 0
        while (currentRun?.status == "in_progress" || currentRun?.status == "queued") {
            kotlinx.coroutines.delay(1000)
            elapsed++
        }
    }

    WarriorBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("محارب • Build Monitor", color = TextPrimary, fontWeight = FontWeight.Bold)
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Background.copy(0.55f))
                )
            },
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ErrorBanner(message = error, onRetry = {
                    error = null
                    scope.launch {
                        repository.getRun(owner, repo, runId)
                            .onSuccess { currentRun = it }
                            .onFailure { error = it.message }
                    }
                })

                val run = currentRun
                if (run == null) {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LuxuryLoadingIndicator(size = 56.dp)
                            Spacer(Modifier.height(16.dp))
                            Text("Connecting to GitHub Actions…", color = TextSecondary)
                        }
                    }
                } else {
                    // Hero status card
                    GlassCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StatusOrb(
                                status = run.status,
                                conclusion = run.conclusion,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            StatusBadge(run.status, run.conclusion)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                run.name ?: "Workflow Run #$runId",
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "$owner/$repo • ${run.headBranch ?: "-"}",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (run.status == "in_progress" || run.status == "queued") {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Elapsed: ${elapsed}s",
                                    color = Accent,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // Workflow steps visualization
                    GlassCard {
                        Text(
                            "Pipeline",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        WorkflowStepsView(
                            status = run.status,
                            conclusion = run.conclusion
                        )
                    }

                    // Meta
                    GlassCard {
                        MetaRow("Run ID", run.id.toString())
                        MetaRow("Created", run.createdAt.take(19).replace('T', ' '))
                        run.runStartedAt?.let {
                            MetaRow("Started", it.take(19).replace('T', ' '))
                        }
                        MetaRow("Updated", run.updatedAt.take(19).replace('T', ' '))
                    }

                    // Actions
                    if (run.status != "completed") {
                        GlowButton(
                            text = if (isCancelling) "Cancelling…" else stringResource(R.string.cancel_build),
                            onClick = {
                                scope.launch {
                                    isCancelling = true
                                    repository.cancelRun(owner, repo, runId)
                                        .onFailure { error = it.message }
                                    isCancelling = false
                                }
                            },
                            primary = false,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isCancelling
                        )
                    }

                    if (run.status == "completed") {
                        if (run.conclusion == "failure") {
                            ErrorBanner(
                                message = "Build failed. Open logs and use AI Auto-Heal to fix errors.",
                                isWarning = false
                            )
                        }
                        if (run.conclusion == "success") {
                            SuccessBanner(message = "Build succeeded. APK artifacts are ready.")
                        }
                        GlowButton(
                            text = stringResource(R.string.view_logs),
                            onClick = { onViewLogs(runId) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (run.conclusion == "success") {
                            GlowButton(
                                text = stringResource(R.string.download_apk),
                                onClick = { onDownloadArtifacts(runId) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        Text(value, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
    }
}
