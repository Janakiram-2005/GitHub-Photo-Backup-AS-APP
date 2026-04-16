package com.photobackup.github.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.MediaStore
import com.photobackup.github.data.model.DeviceImage

/**
 * Fetches images from MediaStore, supporting Android 10+ scoped storage.
 */
object MediaStoreHelper {

    private val PROJECTION = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        MediaStore.Images.Media.DATE_ADDED,
        MediaStore.Images.Media.SIZE
    )

    fun fetchImages(
        contentResolver: ContentResolver,
        sinceTimestamp: Long = 0,
        ascending: Boolean = true
    ): List<DeviceImage> {
        val images = mutableListOf<DeviceImage>()
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

        val selection = if (sinceTimestamp > 0) {
            "${MediaStore.Images.Media.DATE_ADDED} > ?"
        } else null

        val selectionArgs = if (sinceTimestamp > 0) {
            arrayOf(sinceTimestamp.toString())
        } else null

        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} ${if (ascending) "ASC" else "DESC"}"

        contentResolver.query(collection, PROJECTION, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = Uri.withAppendedPath(collection, id.toString()).toString()
                images.add(
                    DeviceImage(
                        id = id,
                        uri = uri,
                        displayName = cursor.getString(nameCol) ?: "unknown",
                        albumName = cursor.getString(bucketCol) ?: "Other",
                        dateAdded = cursor.getLong(dateCol),
                        size = cursor.getLong(sizeCol)
                    )
                )
            }
        }
        return images
    }

    fun fetchAlbums(contentResolver: ContentResolver): List<String> {
        val albums = mutableSetOf<String>()
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

        contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                cursor.getString(bucketCol)?.let { albums.add(it) }
            }
        }
        return albums.toList().sorted()
    }
}
