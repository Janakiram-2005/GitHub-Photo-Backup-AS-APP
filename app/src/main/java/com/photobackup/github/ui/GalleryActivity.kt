package com.photobackup.github.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.photobackup.github.databinding.ActivityGalleryBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GalleryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGalleryBinding
    private val viewModel: GalleryViewModel by viewModels()
    
    private val adapter = GalleryAdapter(
        onItemClick = { item ->
            if (item.isFolder) viewModel.enterFolder(item.path)
        },
        onSelectionChanged = { count ->
            binding.toolbar.title = if (count > 0) "$count Selected" else viewModel.currentPath.ifEmpty { "Gallery" }
        }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGalleryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        observeGallery()
        viewModel.fetchGallery()
    }

    private fun setupUI() {
        binding.rvGallery.layoutManager = GridLayoutManager(this, 3)
        binding.rvGallery.adapter = adapter
        
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.fetchGallery()
        }

        binding.toolbar.setNavigationOnClickListener {
            if (adapter.getSelectedItems().isNotEmpty()) {
                adapter.setSelectionMode(false)
            } else if (!viewModel.goBack()) {
                finish()
            }
        }
    }

    private fun observeGallery() {
        lifecycleScope.launch {
            viewModel.galleryState.collectLatest { state ->
                binding.swipeRefresh.isRefreshing = state is GalleryState.Loading
                
                when (state) {
                    is GalleryState.Success -> {
                        adapter.submitList(state.items)
                        binding.tvEmpty.visibility = if (state.items.isEmpty()) View.VISIBLE else View.GONE
                        binding.toolbar.title = viewModel.currentPath.ifEmpty { "Gallery" }
                        binding.toolbar.setNavigationIcon(if (viewModel.currentPath.isEmpty()) android.R.drawable.ic_menu_revert else android.R.drawable.ic_menu_revert)
                    }
                    is GalleryState.Error -> {
                        Toast.makeText(this@GalleryActivity, state.message, Toast.LENGTH_LONG).show()
                    }
                    else -> {}
                }
            }
        }
    }

    override fun onBackPressed() {
        if (adapter.getSelectedItems().isNotEmpty()) {
            adapter.setSelectionMode(false)
        } else if (!viewModel.goBack()) {
            super.onBackPressed()
        }
    }
}
