package com.photobackup.github.data

import android.content.ContentResolver
import android.util.Base64
import com.photobackup.github.data.model.BackupStatus
import com.photobackup.github.data.model.DeviceImage
import com.photobackup.github.data.model.GitHubUploadRequest
import com.photobackup.github.network.RetrofitClient
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class BackupRepository private constructor(
    private val contentResolver: ContentResolver,
    private val prefs: SecurePreferences
) {
    private val api = RetrofitClient.apiService
    private var isPaused = false
    private var isRunning = false
    private var backupJob: Job? = null

    private val _status = MutableStateFlow<BackupStatus>(BackupStatus.Idle)
    val status: StateFlow<BackupStatus> = _status

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs

    data class LogEntry(val message: String, val timestamp: Long = System.currentTimeMillis())

    companion object {
        @Volatile private var instance: BackupRepository? = null
        fun getInstance(contentResolver: ContentResolver, prefs: SecurePreferences): BackupRepository {
            return instance ?: synchronized(this) {
                instance ?: BackupRepository(contentResolver, prefs).also { instance = it }
            }
        }
    }

    private fun log(msg: String) {
        val currentLogs = _logs.value.toMutableList()
        currentLogs.add(LogEntry(msg))
        val oneHourAgo = System.currentTimeMillis() - 3600000
        _logs.value = currentLogs.filter { it.timestamp > oneHourAgo }.takeLast(500)
    }

    fun togglePause() { 
        isPaused = !isPaused 
        log(if (isPaused) "⏸ Backup Paused" else "▶ Backup Resumed")
    }

    fun stopBackup() { 
        isRunning = false
        backupJob?.cancel()
        _status.value = BackupStatus.Idle
        log("⏹ Backup Stopped")
    }

    suspend fun runBackup(selectedFolders: Set<String>? = null) = withContext(Dispatchers.IO) {
        if (isRunning) return@withContext
        isRunning = true
        
        backupJob = coroutineContext[Job]

        val token = prefs.githubToken
        val owner = prefs.repoOwner
        val repo = prefs.repoName
        val useBearer = prefs.useBearerAuth

        if (token.isBlank() || owner.isBlank() || repo.isBlank()) {
            _status.value = BackupStatus.Failed("Credentials not configured")
            isRunning = false
            return@withContext
        }

        val lastBackup = prefs.lastBackupTimestamp
        log("Scanning for new photos...")

        val allImages = MediaStoreHelper.fetchImages(contentResolver, sinceTimestamp = lastBackup)
        val images = if (selectedFolders != null) {
            allImages.filter { selectedFolders.contains(it.albumName) }
        } else allImages

        if (images.isEmpty()) {
            log("No new images found.")
            _status.value = BackupStatus.Completed(0, 0)
            isRunning = false
            return@withContext
        }

        log("Found ${images.size} images to sync.")
        var uploaded = 0
        var failed = 0
        var maxDateAdded = lastBackup

        images.forEachIndexed { index, image ->
            if (!isRunning) return@forEachIndexed
            while (isPaused) delay(1000)

            _status.value = BackupStatus.InProgress(index + 1, images.size, image.displayName)
            
            val authHeader = if (useBearer) "Bearer $token" else "token $token"
            if (uploadImage(image, owner, repo, authHeader)) {
                uploaded++
                log("✓ ${image.albumName}/${image.displayName}")
                if (image.dateAdded > maxDateAdded) maxDateAdded = image.dateAdded
            } else {
                failed++
                log("✗ Failed: ${image.displayName}")
            }
        }

        if (uploaded > 0) {
            prefs.lastBackupTimestamp = maxDateAdded
            prefs.totalUploaded += uploaded
        }
        
        _status.value = BackupStatus.Completed(uploaded, failed)
        log("Backup complete: $uploaded uploaded.")
        isRunning = false
    }

    private suspend fun uploadImage(image: DeviceImage, owner: String, repo: String, authHeader: String): Boolean {
        return try {
            val bytes = contentResolver.openInputStream(android.net.Uri.parse(image.uri))?.use { it.readBytes() } ?: return false
            val body = GitHubUploadRequest("Backup: ${image.displayName}", Base64.encodeToString(bytes, Base64.NO_WRAP))
            val response = api.uploadFile(owner, repo, "${image.albumName}/${image.displayName}", authHeader, body)
            response.isSuccessful || response.code() == 422
        } catch (e: Exception) { false }
    }
}
