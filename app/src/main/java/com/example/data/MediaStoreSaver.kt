package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException

class MediaStoreSaver(private val context: Context) {

    data class SavedVideo(
        val uri: Uri,
        val displayName: String,
        val sizeBytes: Long
    )

    suspend fun saveToMovies(
        tempMp4File: File,
        desiredDisplayName: String
    ): SavedVideo = withContext(Dispatchers.IO) {
        if (!tempMp4File.exists() || tempMp4File.length() <= 0L) {
            throw IOException("Transcoded output file is empty or missing.")
        }

        val finalSize = tempMp4File.length()
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, desiredDisplayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SnapConvert")
            put(MediaStore.Video.Media.IS_PENDING, 1)
            put(MediaStore.Video.Media.DATE_ADDED, System.currentTimeMillis() / 1000L)
            put(MediaStore.Video.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
        }

        val outputUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IOException("Failed to create MediaStore entry in Movies/SnapConvert.")

        try {
            resolver.openOutputStream(outputUri, "w")?.use { outputStream ->
                FileInputStream(tempMp4File).use { inputStream ->
                    inputStream.copyTo(outputStream, bufferSize = 256 * 1024)
                    outputStream.flush()
                }
            } ?: throw IOException("Failed to open MediaStore output stream.")

            val finalizeValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            resolver.update(outputUri, finalizeValues, null, null)

            SavedVideo(
                uri = outputUri,
                displayName = desiredDisplayName,
                sizeBytes = finalSize
            )
        } catch (e: Exception) {
            try {
                resolver.delete(outputUri, null, null)
            } catch (_: Exception) {
            }
            throw e
        } finally {
            safeDeleteTemp(tempMp4File)
        }
    }

    fun safeDeleteTemp(file: File?) {
        if (file == null) return
        try {
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }
}
