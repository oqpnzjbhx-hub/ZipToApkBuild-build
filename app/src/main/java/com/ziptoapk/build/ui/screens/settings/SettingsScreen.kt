package com.ziptoapk.build.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.R
import com.ziptoapk.build.data.repository.ProjectRepository
import com.ziptoapk.build.data.security.AppLockManager
import com.ziptoapk.build.data.security.SecureStorage
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLanguageChanged: () -> Unit
) {
    val context = LocalContext.current
    val secure = remember { SecureStorage(context) }
    val lockManager = remember { AppLockManager(context) }
    val projectRepo = remember { ProjectRepository(context) }

    var language by remember { mutableStateOf(secure.getLanguage()) }
    var lockEnabled by remember { mutableStateOf(secure.isAppLockEnabled()) }
    var privacyMode by remember { mutableStateOf(secure.isPrivacyMode()) }
    var aiKey by remember { mutableStateOf(secure.getAiApiKey() ?: "") }
    var aiUrl by remember { mutableStateOf(secure.getAiBaseUrl()) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), color = TextPrimary) },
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Language
            SectionTitle("Language / اللغة")
            GlassCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FilterChip(
                        selected = language == "ar",
                        onClick = {
                            language = "ar"
                            secure.setLanguage("ar")
                            applyLocale(context as Activity, "ar")
                            onLanguageChanged()
                        },
                        label = { Text("العربية") }
                    )
                    FilterChip(
                        selected = language == "en",
                        onClick = {
                            language = "en"
                            secure.setLanguage("en")
                            applyLocale(context as Activity, "en")
                            onLanguageChanged()
                        },
                        label = { Text("English") }
                    )
                }
            }

            // Security
            SectionTitle(stringResource(R.string.security))
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingSwitch(
                        title = stringResource(R.string.app_lock),
                        subtitle = stringResource(R.string.biometric),
                        checked = lockEnabled,
                        onCheckedChange = {
                            if (it && !lockManager.canAuthenticate()) {
                                message = "Device does not support biometric / PIN"
                            } else {
                                lockEnabled = it
                                secure.setAppLockEnabled(it)
                            }
                        }
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingSwitch(
                        title = stringResource(R.string.privacy_mode),
                        subtitle = "Hide project names & logs",
                        checked = privacyMode,
                        onCheckedChange = {
                            privacyMode = it
                            secure.setPrivacyMode(it)
                        }
                    )
                }
            }

            // AI
            SectionTitle(stringResource(R.string.ai_settings))
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = aiUrl,
                        onValueChange = { aiUrl = it },
                        label = { Text(stringResource(R.string.ai_provider_url)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors()
                    )
                    OutlinedTextField(
                        value = aiKey,
                        onValueChange = { aiKey = it },
                        label = { Text(stringResource(R.string.ai_api_key)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors()
                    )
                    GlowButton(
                        text = stringResource(R.string.save),
                        onClick = {
                            secure.saveAiBaseUrl(aiUrl.trim())
                            secure.saveAiApiKey(aiKey.trim())
                            message = "AI settings saved"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Danger zone
            SectionTitle("Danger Zone")
            GlassCard {
                Column {
                    Text(
                        stringResource(R.string.clear_sensitive),
                        color = Error,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Deletes tokens, projects metadata, local ZIPs and APKs",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    GlowButton(
                        text = "Wipe All Sensitive Data",
                        onClick = { showClearConfirm = true },
                        primary = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // About
            SectionTitle("About")
            GlassCard {
                Column {
                    Text("ZIP To APK BUILD • محارب", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("Version 1.0.0", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    Text("Real GitHub Actions builder with military-grade local encryption", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }

            message?.let {
                Text(it, color = Success, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Confirm Wipe") },
            text = { Text(stringResource(R.string.clear_data_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    secure.clearAllSensitiveData()
                    projectRepo.clearAll()
                    lockEnabled = false
                    privacyMode = false
                    aiKey = ""
                    showClearConfirm = false
                    message = "All sensitive data wiped"
                }) { Text("Wipe", color = Error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            containerColor = SurfaceElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }
}
}


@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary)
            Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = Primary
            )
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Primary,
    unfocusedBorderColor = BorderSubtle,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = Primary,
    focusedLabelColor = Primary
)

private fun applyLocale(activity: Activity, lang: String) {
    val locale = Locale(lang)
    Locale.setDefault(locale)
    val config = Configuration(activity.resources.configuration)
    config.setLocale(locale)
    activity.resources.updateConfiguration(config, activity.resources.displayMetrics)
    activity.recreate()
}
