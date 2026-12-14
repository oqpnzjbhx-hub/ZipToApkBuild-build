package com.ziptoapk.build.ui.screens.addproject

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ziptoapk.build.R
import com.ziptoapk.build.data.repository.ProjectRepository
import com.ziptoapk.build.ui.components.GlassCard
import com.ziptoapk.build.ui.components.GlowButton
import com.ziptoapk.build.ui.components.LuxuryLoadingIndicator
import com.ziptoapk.build.ui.components.WarriorBackground
import com.ziptoapk.build.ui.components.ErrorBanner
import com.ziptoapk.build.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProjectScreen(
    onBack: () -> Unit,
    onProjectCreated: (String) -> Unit
) {
    val context = LocalContext.current
    val projectRepo = remember { ProjectRepository(context) }
    val scope = rememberCoroutineScope()

    var projectName by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf<String?>(null) }
    var fileSize by remember { mutableStateOf(0L) }
    var isUploading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            error = null
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    fileName = if (nameIdx >= 0) cursor.getString(nameIdx) else "project.zip"
                    fileSize = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                }
            }
            // Validate extension
            val name = fileName ?: ""
            if (!name.lowercase().endsWith(".zip")) {
                error = "Only ZIP files are allowed"
                selectedUri = null
                fileName = null
                fileSize = 0
            } else if (fileSize > 200 * 1024 * 1024) { // 200 MB limit
                error = "File too large (max 200 MB)"
                selectedUri = null
                fileName = null
                fileSize = 0
            } else {
                if (projectName.isBlank()) {
                    projectName = name.removeSuffix(".zip").removeSuffix(".ZIP")
                }
            }
        }
    }

    WarriorBackground {
        Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_project), color = TextPrimary) },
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Drop zone style card
            GlassCard(
                onClick = { launcher.launch(arrayOf("application/zip", "application/x-zip-compressed")) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (fileName == null) "Tap to select ZIP file" else "Change file",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Android Gradle project • Max 200 MB",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            AnimatedVisibility(visible = fileName != null) {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.InsertDriveFile, null, tint = Accent)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(fileName ?: "", color = TextPrimary, fontWeight = FontWeight.Medium)
                            Text(formatBytes(fileSize), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                label = { Text("Project Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Primary,
                    focusedLabelColor = Primary
                )
            )

            if (error != null) {
                Text(error!!, color = Error, style = MaterialTheme.typography.bodySmall)
            }

            if (isUploading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LuxuryLoadingIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Saving project…", color = TextSecondary)
                    }
                }
            } else {
                GlowButton(
                    text = "Create Project",
                    onClick = {
                        if (projectName.isBlank()) {
                            error = "Project name is required"
                            return@GlowButton
                        }
                        if (selectedUri == null) {
                            error = "Please select a ZIP file"
                            return@GlowButton
                        }
                        scope.launch {
                            isUploading = true
                            error = null
                            try {
                                val temp = withContext(Dispatchers.IO) {
                                    val tmp = File(context.cacheDir, "upload_${System.currentTimeMillis()}.zip")
                                    context.contentResolver.openInputStream(selectedUri!!)!!.use { input ->
                                        FileOutputStream(tmp).use { output -> input.copyTo(output) }
                                    }
                                    tmp
                                }
                                val project = projectRepo.createProject(
                                    name = projectName.trim(),
                                    zipFileName = fileName ?: "project.zip",
                                    zipSize = fileSize,
                                    sourceZip = temp
                                )
                                temp.delete()
                                onProjectCreated(project.id)
                            } catch (e: Exception) {
                                error = e.message ?: "Failed to save project"
                            } finally {
                                isUploading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isUploading
                )
            }
        }
    }
}

}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "%.2f MB".format(bytes / (1024.0 * 1024))
}
