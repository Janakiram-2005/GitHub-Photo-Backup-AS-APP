package com.photobackup.github.network

import com.photobackup.github.data.model.GitHubUploadRequest
import com.photobackup.github.data.model.GitHubUploadResponse
import retrofit2.Response
import retrofit2.http.*

interface GitHubApiService {

    @GET("repos/{owner}/{repo}")
    suspend fun testRepoConnection(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") token: String
    ): Response<Unit>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun uploadFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Header("Authorization") token: String,
        @Body body: GitHubUploadRequest
    ): Response<GitHubUploadResponse>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path", encoded = true) path: String,
        @Header("Authorization") token: String
    ): Response<List<GitHubContent>>
}

data class GitHubContent(
    val name: String,
    val path: String,
    val sha: String,
    val type: String,
    val download_url: String?
)
