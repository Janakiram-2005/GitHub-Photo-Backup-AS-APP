package com.photobackup.github.data.model

/**
 * Represents an image on the device fetched via MediaStore.
 */
data class DeviceImage(
    val id: Long,
    val uri: String,
    val displayName: String,
    val albumName: String,
    val dateAdded: Long, // epoch seconds
    val size: Long
)
