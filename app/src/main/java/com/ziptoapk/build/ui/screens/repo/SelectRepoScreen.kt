package com.ziptoapk.build.ui.screens.repo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.R
import com.ziptoapk.build.data.model.GitHubBranch
import com.ziptoapk.build.data.model.GitHubRepo
import com.ziptoapk.build.data.repository.GitHubRepository
import com.ziptoapk.build.data.repository.ProjectRepository
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectRepoScreen(
    projectId: String,
    onBack: () -> Unit,
    onLinked: () -> Unit
) {
    val context = LocalContext.current
    val githubRepo = remember { GitHubRepository(context) }
    val projectRepo = remember { ProjectRepository(context) }
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(0) } // 0 = repos, 1 = branches
    var repos by remember { mutableStateOf<List<GitHubRepo>>(emptyList()) }
    var branches by remember { mutableStateOf<List<GitHubBranch>>(emptyList()) }
    var selectedRepo by remember { mutableStateOf<GitHubRepo?>(null) }
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        githubRepo.listRepos()
            .onSuccess { repos = it; loading = false }
            .onFailure { error = it.message; loading = false }
    }

    val filteredRepos = repos.filter {
        it.fullName.contains(search, ignoreCase = true) ||
                it.name.contains(search, ignoreCase = true)
    }

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (step == 0) stringResource(R.string.github_select_repo)
                        else stringResource(R.string.github_select_branch),
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (step == 1) step = 0 else onBack()
                    }) {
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
                .padding(horizontal = 16.dp)
        ) {
            if (step == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search repositories…", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = TextMuted) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = Primary
                    )
                )
            }

            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LuxuryLoadingIndicator()
                }
            } else if (error != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(error!!, color = Error)
                }
            } else if (step == 0) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredRepos) { repo ->
                        GlassCard(onClick = {
                            selectedRepo = repo
                            loading = true
                            error = null
                            scope.launch {
                                val parts = repo.fullName.split("/")
                                githubRepo.listBranches(parts[0], parts[1])
                                    .onSuccess {
                                        branches = it
                                        selectedBranch = repo.defaultBranch
                                        step = 1
                                        loading = false
                                    }
                                    .onFailure {
                                        error = it.message
                                        loading = false
                                    }
                            }
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (repo.private) Icons.Default.Lock else Icons.Default.Public,
                                    null,
                                    tint = if (repo.private) Warning else Success
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(repo.fullName, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                    if (!repo.description.isNullOrBlank()) {
                                        Text(
                                            repo.description.take(80),
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Branch selection
                Text(
                    "Repository: ${selectedRepo?.fullName}",
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(branches) { branch ->
                        val selected = selectedBranch == branch.name
                        GlassCard(onClick = { selectedBranch = branch.name }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    branch.name,
                                    color = if (selected) Primary else TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (selected) {
                                    Text("✓", color = Primary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GlowButton(
                    text = "Link Repository",
                    onClick = {
                        val repo = selectedRepo ?: return@GlowButton
                        val branch = selectedBranch ?: return@GlowButton
                        projectRepo.linkRepo(projectId, repo.fullName, branch)
                        onLinked()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    enabled = selectedBranch != null
                )
            }
        }
    }
}
}
