package com.photobackup.github.service

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.photobackup.github.R
import com.photobackup.github.data.BackupRepository
import com.photobackup.github.data.SecurePreferences
import com.photobackup.github.data.model.BackupStatus
import com.photobackup.github.ui.MainActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest

class BackupForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var repository: BackupRepository
    private val NOTIFICATION_ID = 101
    private val CHANNEL_ID = "backup_service_channel"

    override fun onCreate() {
        super.onCreate()
        val prefs = SecurePreferences(applicationContext)
        repository = BackupRepository.getInstance(applicationContext.contentResolver, prefs)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification("Starting backup..."))
        
        observeStatus()
    }

    private fun observeStatus() {
        serviceScope.launch {
            repository.status.collectLatest { status ->
                when (status) {
                    is BackupStatus.InProgress -> {
                        updateNotification("Uploading ${status.current}/${status.total}: ${status.currentFile}")
                    }
                    is BackupStatus.Completed -> {
                        updateNotification("Backup Complete: ${status.uploaded} uploaded")
                        stopForeground(false)
                    }
                    is BackupStatus.Failed -> {
                        updateNotification("Backup Failed: ${status.message}")
                        stopForeground(false)
                    }
                    else -> {}
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val folders = intent?.getStringArrayExtra("FOLDERS")?.toSet()
        serviceScope.launch {
            repository.runBackup(folders)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun createNotification(content: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GitHub Photo Backup")
            .setContentText(content)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(content: String) {
        val notification = createNotification(content)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Backup Service",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
