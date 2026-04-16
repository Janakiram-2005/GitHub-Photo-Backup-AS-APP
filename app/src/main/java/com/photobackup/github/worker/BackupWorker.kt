package com.photobackup.github.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.photobackup.github.data.BackupRepository
import com.photobackup.github.data.SecurePreferences
import java.util.concurrent.TimeUnit

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = SecurePreferences(applicationContext)
        val repository = BackupRepository.getInstance(applicationContext.contentResolver, prefs)

        showNotification("Auto Backup Started", "Scanning for new photos...")
        
        return try {
            repository.runBackup()
            showNotification("Backup Complete", "Your photos are safe on GitHub.")
            Result.success()
        } catch (e: Exception) {
            showNotification("Backup Failed", e.message ?: "Unknown error")
            Result.retry()
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "backup_channel"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Photo Backup", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(1, notification)
    }

    companion object {
        fun schedule(context: Context) {
            val prefs = SecurePreferences(context)
            val interval = prefs.autoBackupIntervalHours.toLong()

            val request = PeriodicWorkRequestBuilder<BackupWorker>(interval, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build())
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "AutoBackup",
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("AutoBackup")
        }
    }
}
