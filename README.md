# GitHub Photo Backup & Gallery System

An Android app that automatically backs up photos to a GitHub repository, preserving album structure.

## Setup Instructions

### 1. Create a GitHub Personal Access Token (PAT)
1. Go to GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)
2. Click "Generate new token (classic)"
3. Give it a name like "Photo Backup"
4. Select scope: `repo` (full control of private repositories)
5. Click "Generate token" and **copy it immediately**

### 2. Create a GitHub Repository
1. Create a new repository on GitHub (can be private)
2. Initialize with a README (so it has a default branch)
3. Note the owner (your username) and repo name

### 3. Run the App
1. Open the project in Android Studio (Hedgehog or newer)
2. Sync Gradle files
3. Run on a device or emulator with API 29+
4. Enter your GitHub username, repo name, and PAT
5. Click "Save Configuration"
6. Click "Start Backup"

### 4. Features
- **Incremental backup**: Only uploads new photos since last backup
- **Album preservation**: Maintains folder structure (Camera/, Screenshots/, etc.)
- **Duplicate prevention**: Skips already-uploaded files (HTTP 422)
- **Background backup**: Toggle auto-backup for every 6 hours via WorkManager
- **Secure storage**: Token stored in EncryptedSharedPreferences
- **Retry logic**: Automatic retries with exponential backoff
- **Rate limit handling**: Pauses on GitHub API rate limits

## Architecture
- **MVVM** with ViewModel + StateFlow
- **Repository pattern** for data layer
- **Retrofit + OkHttp** for networking
- **WorkManager** for background jobs
- **EncryptedSharedPreferences** for secure storage

## Requirements
- Android 10+ (API 29+)
- Internet connection
- Photos permission
