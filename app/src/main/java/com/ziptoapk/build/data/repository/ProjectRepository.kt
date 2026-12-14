package com.ziptoapk.build.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ziptoapk.build.data.model.LocalProject
import com.ziptoapk.build.data.security.SecureStorage
import java.io.File
import java.util.UUID

/**
 * Local persistence for projects metadata.
 * ZIP files stored in app private storage.
 * Sensitive fields never written in clear text.
 */
class ProjectRepository(private val context: Context) {

    private val gson = Gson()
    private val prefs = context.getSharedPreferences("projects_meta", Context.MODE_PRIVATE)
    private val projectsDir = File(context.filesDir, "projects").also { it.mkdirs() }
    private val apkDir = File(context.filesDir, "apks").also { it.mkdirs() }

    fun getAllProjects(): List<LocalProject> {
        val json = prefs.getString("projects", "[]") ?: "[]"
        val type = object : TypeToken<List<LocalProject>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveProject(project: LocalProject) {
        val list = getAllProjects().toMutableList()
        val idx = list.indexOfFirst { it.id == project.id }
        if (idx >= 0) list[idx] = project else list.add(0, project)
        prefs.edit().putString("projects", gson.toJson(list)).apply()
    }

    fun deleteProject(id: String) {
        val list = getAllProjects().filter { it.id != id }
        prefs.edit().putString("projects", gson.toJson(list)).apply()
        File(projectsDir, "$id.zip").delete()
    }

    fun getProject(id: String): LocalProject? = getAllProjects().find { it.id == id }

    fun getZipFile(projectId: String): File = File(projectsDir, "$projectId.zip")

    fun saveZip(projectId: String, source: File): File {
        val dest = getZipFile(projectId)
        source.copyTo(dest, overwrite = true)
        return dest
    }

    fun getApkDir(): File = apkDir

    fun createProject(
        name: String,
        zipFileName: String,
        zipSize: Long,
        sourceZip: File?
    ): LocalProject {
        val id = UUID.randomUUID().toString()
        sourceZip?.let { saveZip(id, it) }
        val project = LocalProject(
            id = id,
            name = name,
            zipFileName = zipFileName,
            zipSizeBytes = zipSize,
            uploadedAt = System.currentTimeMillis(),
            repoFullName = null,
            branch = null,
            lastRunId = null,
            lastStatus = null,
            lastConclusion = null
        )
        saveProject(project)
        return project
    }

    fun updateBuildInfo(
        projectId: String,
        runId: Long?,
        status: String?,
        conclusion: String?,
        durationMs: Long? = null
    ) {
        val p = getProject(projectId) ?: return
        saveProject(
            p.copy(
                lastRunId = runId ?: p.lastRunId,
                lastStatus = status ?: p.lastStatus,
                lastConclusion = conclusion,
                lastBuildDurationMs = durationMs ?: p.lastBuildDurationMs
            )
        )
    }

    fun linkRepo(projectId: String, repoFullName: String, branch: String) {
        val p = getProject(projectId) ?: return
        saveProject(p.copy(repoFullName = repoFullName, branch = branch))
    }

    fun clearAll() {
        getAllProjects().forEach { deleteProject(it.id) }
        prefs.edit().clear().apply()
        projectsDir.listFiles()?.forEach { it.delete() }
        apkDir.listFiles()?.forEach { it.delete() }
    }
}
