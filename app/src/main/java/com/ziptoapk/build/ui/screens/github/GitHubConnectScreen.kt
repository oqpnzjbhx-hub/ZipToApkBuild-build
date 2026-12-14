package com.ziptoapk.build.ui.screens.github

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ziptoapk.build.R
import com.ziptoapk.build.data.repository.GitHubRepository
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubConnectScreen(
    onBack: () -> Unit,
    onConnected: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { GitHubRepository(context) }
    val scope = rememberCoroutineScope()

    var token by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var connectedUser by remember { mutableStateOf(repo.getSavedUser()) }

    val isConnected = connectedUser.first != null

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.github_connect), color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = androidx.compose.ui.graphics.Color.Transparent.copy(alpha = 0.9f))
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (isConnected) {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = connectedUser.second,
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.github_connected, connectedUser.first ?: ""),
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Token stored securely (encrypted)",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                GlowButton(
                    text = stringResource(R.string.github_disconnect),
                    onClick = {
                        repo.disconnect()
                        connectedUser = null to null
                    },
                    primary = false,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Create a Personal Access Token on GitHub with scopes:\n• repo\n• workflow",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it; error = null },
                    label = { Text(stringResource(R.string.github_token_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                null,
                                tint = TextSecondary
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = BorderSubtle,
                        focusedLabelColor = Primary,
                        cursorColor = Primary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                )

                if (error != null) {
                    Text(
                        text = error!!,
                        color = Error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (isLoading) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LuxuryLoadingIndicator(size = 40.dp)
                    }
                } else {
                    GlowButton(
                        text = stringResource(R.string.github_verify),
                        onClick = {
                            if (token.isBlank()) {
                                error = "Token cannot be empty"
                                return@GlowButton
                            }
                            scope.launch {
                                isLoading = true
                                error = null
                                val result = repo.verifyAndSaveToken(token.trim())
                                isLoading = false
                                result.onSuccess { user ->
                                    connectedUser = user.login to user.avatarUrl
                                    onConnected()
                                }.onFailure {
                                    error = it.message
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
}
