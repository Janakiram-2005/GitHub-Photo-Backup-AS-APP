package com.photobackup.github.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.photobackup.github.databinding.ActivitySettingsBinding
import com.photobackup.github.worker.BackupWorker
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: BackupViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadConfig()
        observeTestStatus()
    }

    private fun setupUI() {
        binding.toolbar.setNavigationOnClickListener { finish() }

        val intervals = arrayOf(1, 2, 6, 12, 24)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, intervals.map { "$it Hours" })
        binding.spinnerInterval.adapter = adapter

        binding.btnSave.setOnClickListener {
            val owner = binding.etOwner.text.toString().trim()
            val repo = binding.etRepo.text.toString().trim()
            val token = binding.etToken.text.toString().trim()
            val useBearer = binding.switchUseBearer.isChecked
            val interval = intervals[binding.spinnerInterval.selectedItemPosition]
            
            if (owner.isBlank() || repo.isBlank() || token.isBlank()) {
                Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            viewModel.saveAndTestConfig(owner, repo, token, useBearer)
            viewModel.setAutoBackupInterval(interval)
        }

        binding.switchAutoBackup.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setAutoBackup(isChecked)
            if (isChecked) BackupWorker.schedule(this) else BackupWorker.cancel(this)
        }
    }

    private fun loadConfig() {
        val config = viewModel.getConfig()
        binding.etOwner.setText(config.owner)
        binding.etRepo.setText(config.repo)
        binding.etToken.setText(config.token)
        binding.switchUseBearer.isChecked = config.useBearer
        binding.switchAutoBackup.isChecked = viewModel.autoBackupEnabled
        
        val intervals = arrayOf(1, 2, 6, 12, 24)
        val index = intervals.indexOf(viewModel.autoBackupIntervalHours).coerceAtLeast(0)
        binding.spinnerInterval.setSelection(index)
    }

    private fun observeTestStatus() {
        lifecycleScope.launch {
            viewModel.connectionTestStatus.collectLatest { status ->
                status?.let {
                    Toast.makeText(this@SettingsActivity, it, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
