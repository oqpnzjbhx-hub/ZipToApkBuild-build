package com.ziptoapk.build.data.repository

import android.content.Context
import com.ziptoapk.build.data.api.GitHubApi
import com.ziptoapk.build.data.api.GitHubClient
import com.ziptoapk.build.data.model.*
import com.ziptoapk.build.data.security.SecureStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import java.io.FileOutputStream

class GitHubRepository(context: Context) {

    private val secureStorage = SecureStorage(context)
    private val api: GitHubApi = GitHubClient.create { secureStorage.getGitHubToken() }
    private val appContext = context.applicationContext

    fun getToken(): String? = secureStorage.getGitHubToken()
    fun hasToken(): Boolean = secureStorage.hasGitHubToken()
    fun getSavedUser(): Pair<String?, String?> =
        secureStorage.getGitHubUser() to secureStorage.getGitHubAvatar()

    suspend fun verifyAndSaveToken(token: String): Result<GitHubUser> {
        return try {
            val user = api.getAuthenticatedUser("Bearer $token")
            // Basic permission check – if we can list repos we have at least repo scope
            api.listUserRepos("Bearer $token", perPage = 1)
            secureStorage.saveGitHubToken(token)
            secureStorage.saveGitHubUser(user.login, user.avatarUrl)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception("Invalid token or missing permissions (repo + workflow required): ${e.message}"))
        }
    }

    fun disconnect() {
        secureStorage.clearGitHub()
    }

    suspend fun listRepos(): Result<List<GitHubRepo>> {
        return try {
            val repos = api.listUserRepos("Bearer ${requireToken()}")
            Result.success(repos)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    suspend fun listBranches(owner: String, repo: String): Result<List<GitHubBranch>> {
        return try {
            val branches = api.listBranches("Bearer ${requireToken()}", owner, repo)
            Result.success(branches)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    /**
     * Triggers a workflow_dispatch.
     * workflowId can be the file name e.g. "android.yml" or the numeric id.
     */
    suspend fun triggerBuild(
        owner: String,
        repo: String,
        workflowId: String = "android.yml",
        branch: String
    ): Result<Unit> {
        return try {
            val response = api.triggerWorkflow(
                auth = "Bearer ${requireToken()}",
                owner = owner,
                repo = repo,
                workflowId = workflowId,
                body = WorkflowDispatchRequest(ref = branch)
            )
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to trigger workflow: HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    suspend fun getLatestRuns(owner: String, repo: String, branch: String? = null): Result<List<WorkflowRun>> {
        return try {
            val response = api.listWorkflowRuns(
                auth = "Bearer ${requireToken()}",
                owner = owner,
                repo = repo,
                branch = branch
            )
            Result.success(response.workflowRuns)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    suspend fun getRun(owner: String, repo: String, runId: Long): Result<WorkflowRun> {
        return try {
            val run = api.getWorkflowRun("Bearer ${requireToken()}", owner, repo, runId)
            Result.success(run)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    /**
     * Live polling of a workflow run status.
     */
    fun observeRun(owner: String, repo: String, runId: Long): Flow<WorkflowRun> = flow {
        while (true) {
            val run = api.getWorkflowRun("Bearer ${requireToken()}", owner, repo, runId)
            emit(run)
            if (run.status == "completed") break
            delay(4000) // poll every 4 seconds
        }
    }

    suspend fun cancelRun(owner: String, repo: String, runId: Long): Result<Unit> {
        return try {
            val response = api.cancelWorkflowRun("Bearer ${requireToken()}", owner, repo, runId)
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Cancel failed: HTTP ${response.code()}"))
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    suspend fun downloadLogs(owner: String, repo: String, runId: Long): Result<String> {
        return try {
            val body = api.downloadRunLogs("Bearer ${requireToken()}", owner, repo, runId)
            // GitHub returns a zip of logs. For simplicity we save and note that.
            // In production you would unzip and concatenate the .txt files.
            val cacheFile = File(appContext.cacheDir, "logs_$runId.zip")
            body.byteStream().use { input ->
                FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output)
                }
            }
            Result.success(cacheFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    suspend fun listArtifacts(owner: String, repo: String, runId: Long): Result<List<Artifact>> {
        return try {
            val response = api.listRunArtifacts("Bearer ${requireToken()}", owner, repo, runId)
            Result.success(response.artifacts)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    suspend fun downloadArtifact(
        owner: String,
        repo: String,
        artifactId: Long,
        targetFile: File
    ): Result<File> {
        return try {
            val body = api.downloadArtifact("Bearer ${requireToken()}", owner, repo, artifactId)
            body.byteStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            Result.success(targetFile)
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    private fun requireToken(): String {
        return secureStorage.getGitHubToken()
            ?: throw Exception("GitHub token not found. Please reconnect.")
    }

    private fun mapException(e: Exception): Exception {
        val msg = e.message ?: ""
        return when {
            msg.contains("401") || msg.contains("Unauthorized") ->
                Exception("Token expired or invalid. Please reconnect GitHub.")
            msg.contains("403") ->
                Exception("Insufficient permissions. Token needs 'repo' and 'workflow' scopes.")
            msg.contains("404") ->
                Exception("Resource not found. Check repository name and workflow file.")
            else -> Exception(msg.ifBlank { "Network or unknown error" })
        }
    }
}
