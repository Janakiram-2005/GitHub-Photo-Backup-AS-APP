package com.photobackup.github.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ActionMode
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.photobackup.github.R
import com.photobackup.github.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val galleryViewModel: GalleryViewModel by viewModels()
    private var actionMode: ActionMode? = null
    
    private val adapter = GalleryAdapter(
        onItemClick = { item -> 
            if (item.isFolder) galleryViewModel.enterFolder(item.path)
        },
        onSelectionChanged = { count ->
            if (count == 0) actionMode?.finish()
            else actionMode?.title = "$count selected"
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        observeGallery()
        galleryViewModel.fetchGallery()
    }

    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        
        binding.rvGallery.layoutManager = GridLayoutManager(this, 3)
        binding.rvGallery.adapter = adapter
        
        binding.swipeRefresh.setOnRefreshListener {
            galleryViewModel.fetchGallery()
        }

        binding.tvFooterEmail.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:msjanakiram2005@gmail.com")
            }
            startActivity(intent)
        }

        binding.tvFooterLinkedIn.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.linkedin.com/in/janakiram-malli-reddy-gari/"))
            startActivity(intent)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.gallery_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_backup -> {
                startActivity(Intent(this, BackupActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun observeGallery() {
        lifecycleScope.launch {
            galleryViewModel.galleryState.collectLatest { state ->
                binding.swipeRefresh.isRefreshing = state is GalleryState.Loading
                when (state) {
                    is GalleryState.Success -> {
                        adapter.submitList(state.items)
                        binding.tvEmpty.visibility = if (state.items.isEmpty()) View.VISIBLE else View.GONE
                        supportActionBar?.title = galleryViewModel.currentPath.ifEmpty { "GitHub Photos" }
                        updateHomeButton()
                    }
                    is GalleryState.Error -> {
                        val msg = when {
                            state.message.contains("Unable to resolve host") -> "No Internet Connection"
                            state.message.contains("401") -> "Token Error: Check GitHub Settings"
                            state.message.contains("timeout") -> "Slow Connection: Request Timed Out"
                            else -> state.message
                        }
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                    }
                    else -> {}
                }
            }
        }
    }

    private fun updateHomeButton() {
        if (galleryViewModel.currentPath.isNotEmpty()) {
            binding.toolbar.setNavigationIcon(android.R.drawable.ic_menu_revert)
            binding.toolbar.setNavigationOnClickListener { galleryViewModel.goBack() }
        } else {
            binding.toolbar.navigationIcon = null
        }
    }

    override fun onBackPressed() {
        if (adapter.getSelectedItems().isNotEmpty()) {
            adapter.setSelectionMode(false)
        } else if (!galleryViewModel.goBack()) {
            super.onBackPressed()
        }
    }
}
