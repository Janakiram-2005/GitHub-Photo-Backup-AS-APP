package com.photobackup.github.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.text.method.ScrollingMovementMethod
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.photobackup.github.data.model.BackupStatus
import com.photobackup.github.databinding.ActivityBackupBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class BackupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupBinding
    private val viewModel: BackupViewModel by viewModels()
    private var selectedFolders: MutableSet<String> = mutableSetOf()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startBackup()
        else Toast.makeText(this, "Permission required", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBackupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        observeStatus()
    }

    private fun setupUI() {
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvLogs.movementMethod = ScrollingMovementMethod()

        binding.btnSelectFolders.setOnClickListener { showFolderSelectionDialog() }
        binding.btnStartBackup.setOnClickListener { checkPermissionAndBackup() }
        binding.btnPause.setOnClickListener { viewModel.togglePause() }
        binding.btnStop.setOnClickListener { viewModel.stopBackup() }
        
        binding.btnDownloadLogs.setOnClickListener { exportLogs() }
    }

    private fun exportLogs() {
        try {
            val logText = binding.tvLogs.text.toString()
            if (logText.isEmpty()) return

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "backup_log_$timestamp.txt"
            val file = File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName)
            
            file.writeText(logText)
            Toast.makeText(this, "Logs saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showFolderSelectionDialog() {
        val albums = viewModel.albums.value.toTypedArray()
        if (albums.isEmpty()) {
            Toast.makeText(this, "No albums found", Toast.LENGTH_SHORT).show()
            return
        }

        val checkedItems = BooleanArray(albums.size) { i -> selectedFolders.contains(albums[i]) }

        AlertDialog.Builder(this)
            .setTitle("Select Folders")
            .setMultiChoiceItems(albums, checkedItems) { _, which, isChecked ->
                if (isChecked) selectedFolders.add(albums[which])
                else selectedFolders.remove(albums[which])
            }
            .setPositiveButton("OK") { _, _ ->
                binding.tvSelectedFolders.text = if (selectedFolders.isEmpty()) "Backing up: All Folders" 
                else "Backing up: ${selectedFolders.size} selected folders"
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun checkPermissionAndBackup() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            startBackup()
        } else {
            permissionLauncher.launch(permission)
        }
    }

    private fun startBackup() {
        viewModel.startBackup(if (selectedFolders.isEmpty()) null else selectedFolders)
    }

    private fun observeStatus() {
        lifecycleScope.launch {
            viewModel.status.collectLatest { status ->
                when (status) {
                    is BackupStatus.Idle -> {
                        binding.tvStatus.text = "Ready to backup"
                        binding.layoutControls.visibility = View.GONE
                        binding.btnStartBackup.isEnabled = true
                    }
                    is BackupStatus.InProgress -> {
                        binding.tvStatus.text = "Uploading: ${status.current}/${status.total}\n${status.currentFile}"
                        binding.progressBar.max = status.total
                        binding.progressBar.progress = status.current
                        binding.layoutControls.visibility = View.VISIBLE
                        binding.btnStartBackup.isEnabled = false
                    }
                    is BackupStatus.Completed -> {
                        binding.tvStatus.text = "Backup Complete: ${status.uploaded} uploaded"
                        binding.layoutControls.visibility = View.GONE
                        binding.btnStartBackup.isEnabled = true
                    }
                    is BackupStatus.Failed -> {
                        binding.tvStatus.text = "Failed: ${status.message}"
                        binding.layoutControls.visibility = View.GONE
                        binding.btnStartBackup.isEnabled = true
                    }
                }
            }
        }

        lifecycleScope.launch {
            viewModel.logs.collectLatest { logs ->
                binding.tvLogs.text = logs.joinToString("\n") { 
                    "[${SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it.timestamp))}] ${it.message}"
                }
            }
        }
    }
}
