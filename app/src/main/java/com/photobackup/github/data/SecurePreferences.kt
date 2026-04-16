package com.photobackup.github.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePreferences(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "secure_backup_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var githubToken: String
        get() = prefs.getString(KEY_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    var repoOwner: String
        get() = prefs.getString(KEY_OWNER, "") ?: ""
        set(value) = prefs.edit().putString(KEY_OWNER, value).apply()

    var repoName: String
        get() = prefs.getString(KEY_REPO, "") ?: ""
        set(value) = prefs.edit().putString(KEY_REPO, value).apply()

    var lastBackupTimestamp: Long
        get() = prefs.getLong(KEY_LAST_BACKUP, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_BACKUP, value).apply()

    var totalUploaded: Int
        get() = prefs.getInt(KEY_TOTAL_UPLOADED, 0)
        set(value) = prefs.edit().putInt(KEY_TOTAL_UPLOADED, value).apply()

    var autoBackupEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_BACKUP, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_BACKUP, value).apply()

    var autoBackupIntervalHours: Int
        get() = prefs.getInt(KEY_BACKUP_INTERVAL, 6)
        set(value) = prefs.edit().putInt(KEY_BACKUP_INTERVAL, value).apply()

    var useBearerAuth: Boolean
        get() = prefs.getBoolean(KEY_USE_BEARER, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_BEARER, value).apply()

    companion object {
        private const val KEY_TOKEN = "github_token"
        private const val KEY_OWNER = "repo_owner"
        private const val KEY_REPO = "repo_name"
        private const val KEY_LAST_BACKUP = "last_backup_timestamp"
        private const val KEY_TOTAL_UPLOADED = "total_uploaded"
        private const val KEY_AUTO_BACKUP = "auto_backup_enabled"
        private const val KEY_BACKUP_INTERVAL = "auto_backup_interval"
        private const val KEY_USE_BEARER = "use_bearer_auth"
    }
}
