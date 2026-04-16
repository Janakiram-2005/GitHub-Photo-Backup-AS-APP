package com.photobackup.github.data.model

import com.google.gson.annotations.SerializedName

data class GitHubUploadResponse(
    @SerializedName("content") val content: GitHubContent?
)

data class GitHubContent(
    @SerializedName("name") val name: String,
    @SerializedName("path") val path: String,
    @SerializedName("sha") val sha: String,
    @SerializedName("size") val size: Long
)
