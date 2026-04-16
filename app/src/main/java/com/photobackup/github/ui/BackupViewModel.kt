package com.photobackup.github.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photobackup.github.data.BackupRepository
import com.photobackup.github.data.MediaStoreHelper
import com.photobackup.github.data.SecurePreferences
import com.photobackup.github.data.model.BackupStatus
import com.photobackup.github.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BackupViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = SecurePreferences(application)
    private val repository = BackupRepository.getInstance(application.contentResolver, prefs)
    private val api = RetrofitClient.apiService

    val status: StateFlow<BackupStatus> = repository.status
    val logs: StateFlow<List<BackupRepository.LogEntry>> = repository.logs

    private val _albums = MutableStateFlow<List<String>>(emptyList())
    val albums: StateFlow<List<String>> = _albums

    private val _connectionTestStatus = MutableStateFlow<String?>(null)
    val connectionTestStatus: StateFlow<String?> = _connectionTestStatus

    val lastBackupTimestamp: Long get() = prefs.lastBackupTimestamp
    val totalUploaded: Int get() = prefs.totalUploaded
    val autoBackupEnabled: Boolean get() = prefs.autoBackupEnabled
    val autoBackupIntervalHours: Int get() = prefs.autoBackupIntervalHours
    val useBearerAuth: Boolean get() = prefs.useBearerAuth

    init {
        fetchAlbums()
    }

    fun fetchAlbums() {
        viewModelScope.launch {
            _albums.value = MediaStoreHelper.fetchAlbums(getApplication<Application>().contentResolver)
        }
    }

    fun startBackup(selectedFolders: Set<String>? = null) {
        viewModelScope.launch { repository.runBackup(selectedFolders) }
    }

    fun togglePause() {
        repository.togglePause()
    }

    fun stopBackup() {
        repository.stopBackup()
    }

    fun setAutoBackupInterval(hours: Int) {
        prefs.autoBackupIntervalHours = hours
    }

    fun saveAndTestConfig(owner: String, repo: String, token: String, useBearer: Boolean) {
        var finalOwner = owner
        var finalRepo = repo

        if (owner.contains("/")) {
            val parts = owner.split("/")
            finalOwner = parts[0].trim()
            finalRepo = parts[1].trim()
        } else if (repo.contains("/")) {
            val parts = repo.split("/")
            finalOwner = parts[0].trim()
            finalRepo = parts[1].trim()
        }

        prefs.repoOwner = finalOwner
        prefs.repoName = finalRepo
        prefs.githubToken = token
        prefs.useBearerAuth = useBearer
        
        testConnection(finalOwner, finalRepo, token, useBearer)
    }

    private fun testConnection(owner: String, repo: String, token: String, useBearer: Boolean) {
        viewModelScope.launch {
            _connectionTestStatus.value = "Testing connection..."
            try {
                val authHeader = if (useBearer) "Bearer $token" else "token $token"
                val response = api.testRepoConnection(owner, repo, authHeader)
                if (response.isSuccessful) {
                    _connectionTestStatus.value = "Success! Repository found."
                } else {
                    _connectionTestStatus.value = when(response.code()) {
                        401 -> "Error: Invalid Token (401)"
                        404 -> "Error: Repo Not Found (404)"
                        else -> "Failed: HTTP ${response.code()}"
                    }
                }
            } catch (e: Exception) {
                _connectionTestStatus.value = "Error: Check your Internet connection"
            }
        }
    }

    fun getConfig(): Config {
        return Config(prefs.repoOwner, prefs.repoName, prefs.githubToken, prefs.useBearerAuth)
    }

    fun setAutoBackup(enabled: Boolean) {
        prefs.autoBackupEnabled = enabled
    }

    data class Config(val owner: String, val repo: String, val token: String, val useBearer: Boolean)
}
