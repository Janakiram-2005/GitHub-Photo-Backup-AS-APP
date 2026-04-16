package com.photobackup.github.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photobackup.github.data.SecurePreferences
import com.photobackup.github.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Stack

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = SecurePreferences(application)
    private val api = RetrofitClient.apiService

    private val _galleryState = MutableStateFlow<GalleryState>(GalleryState.Idle)
    val galleryState: StateFlow<GalleryState> = _galleryState

    private val pathStack = Stack<String>()
    val currentPath: String get() = if (pathStack.isEmpty()) "" else pathStack.peek()

    fun fetchGallery(path: String = currentPath) {
        viewModelScope.launch {
            _galleryState.value = GalleryState.Loading
            
            val token = prefs.githubToken
            val owner = prefs.repoOwner
            val repo = prefs.repoName
            val useBearer = prefs.useBearerAuth
            
            if (token.isBlank() || owner.isBlank() || repo.isBlank()) {
                _galleryState.value = GalleryState.Error("Credentials not configured")
                return@launch
            }

            try {
                val authHeader = if (useBearer) "Bearer $token" else "token $token"
                val response = api.getContents(owner, repo, path, authHeader)
                
                if (response.isSuccessful) {
                    val contents = response.body() ?: emptyList()
                    val items = contents.map { 
                        GalleryItem(
                            name = it.name,
                            path = it.path,
                            downloadUrl = it.download_url ?: "",
                            isFolder = it.type == "dir"
                        )
                    }.sortedWith(compareByDescending<GalleryItem> { it.isFolder }.thenBy { it.name })
                    
                    _galleryState.value = GalleryState.Success(items)
                } else {
                    _galleryState.value = GalleryState.Error("HTTP ${response.code()}: ${response.message()}")
                }
            } catch (e: Exception) {
                _galleryState.value = GalleryState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun enterFolder(path: String) {
        pathStack.push(path)
        fetchGallery(path)
    }

    fun goBack(): Boolean {
        if (pathStack.isEmpty()) return false
        pathStack.pop()
        fetchGallery()
        return true
    }
}

sealed class GalleryState {
    object Idle : GalleryState()
    object Loading : GalleryState()
    data class Success(val items: List<GalleryItem>) : GalleryState()
    data class Error(val message: String) : GalleryState()
}

data class GalleryItem(
    val name: String,
    val path: String,
    val downloadUrl: String,
    val isFolder: Boolean
)
