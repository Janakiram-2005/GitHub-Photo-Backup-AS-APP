package com.photobackup.github.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request body for GitHub Contents API PUT.
 */
data class GitHubUploadRequest(
    @SerializedName("message") val message: String,
    @SerializedName("content") val content: String, // Base64 encoded
    @SerializedName("sha") val sha: String? = null  // Required for updates
)
