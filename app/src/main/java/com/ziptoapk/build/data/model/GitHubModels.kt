package com.ziptoapk.build.data.model

import com.google.gson.annotations.SerializedName

data class GitHubUser(
    val login: String,
    val id: Long,
    @SerializedName("avatar_url") val avatarUrl: String?,
    val name: String?,
    val email: String?
)

data class GitHubRepo(
    val id: Long,
    val name: String,
    @SerializedName("full_name") val fullName: String,
    val private: Boolean,
    @SerializedName("default_branch") val defaultBranch: String,
    @SerializedName("html_url") val htmlUrl: String,
    val description: String?
)

data class GitHubBranch(
    val name: String,
    val protected: Boolean = false
)

data class Workflow(
    val id: Long,
    val name: String,
    val path: String,
    val state: String,
    @SerializedName("html_url") val htmlUrl: String
)

data class WorkflowRun(
    val id: Long,
    val name: String?,
    @SerializedName("head_branch") val headBranch: String?,
    val status: String,          // queued, in_progress, completed
    val conclusion: String?,     // success, failure, cancelled, null while running
    @SerializedName("html_url") val htmlUrl: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String,
    @SerializedName("run_started_at") val runStartedAt: String?,
    @SerializedName("jobs_url") val jobsUrl: String?,
    @SerializedName("logs_url") val logsUrl: String?,
    @SerializedName("artifacts_url") val artifactsUrl: String?,
    @SerializedName("cancel_url") val cancelUrl: String?
)

data class Artifact(
    val id: Long,
    val name: String,
    val size_in_bytes: Long,
    @SerializedName("archive_download_url") val archiveDownloadUrl: String,
    @SerializedName("expired") val expired: Boolean,
    @SerializedName("created_at") val createdAt: String
)

data class ArtifactsResponse(
    @SerializedName("total_count") val totalCount: Int,
    val artifacts: List<Artifact>
)

data class WorkflowRunsResponse(
    @SerializedName("total_count") val totalCount: Int,
    @SerializedName("workflow_runs") val workflowRuns: List<WorkflowRun>
)

data class WorkflowDispatchRequest(
    val ref: String,
    val inputs: Map<String, String> = emptyMap()
)

/** Local project representation */
data class LocalProject(
    val id: String,
    val name: String,
    val zipFileName: String,
    val zipSizeBytes: Long,
    val uploadedAt: Long,
    val repoFullName: String?,
    val branch: String?,
    val lastRunId: Long?,
    val lastStatus: String?,
    val lastConclusion: String?,
    val lastBuildDurationMs: Long? = null
)
