package com.photobackup.github.data.model

/**
 * Represents the current backup operation status.
 */
sealed class BackupStatus {
    data object Idle : BackupStatus()
    data class InProgress(val current: Int, val total: Int, val currentFile: String) : BackupStatus()
    data class Completed(val uploaded: Int, val failed: Int) : BackupStatus()
    data class Failed(val message: String) : BackupStatus()
}
