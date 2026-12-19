package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class VideoMetadataInspector(private val context: Context) {

    suspend fun inspect(uri: Uri): VideoMetadata = withContext(Dispatchers.IO) {
        val (displayName, fileSizeBytesFromResolver) = queryNameAndSize(uri)
        val fileSizeBytes = if (fileSizeBytesFromResolver > 0L) {
            fileSizeBytesFromResolver
        } else {
            querySizeViaDescriptor(uri)
        }

        var rawWidth = 0
        var rawHeight = 0
        var rotation = 0
        var durationMs = 0L
        var extractorVideoBitrate = 0L
        var extractorAudioBitrate = 0L
        var extractorFps = 0f
        var videoMime = "video/mp4"
        var hasAudio = false
        var audioMime: String? = null
        var colorTransfer = 0

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") && rawWidth == 0) {
                    videoMime = mime
                    rawWidth = format.getIntSafe(MediaFormat.KEY_WIDTH)
                    rawHeight = format.getIntSafe(MediaFormat.KEY_HEIGHT)
                    if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                        rotation = format.getIntSafe(MediaFormat.KEY_ROTATION)
                    }
                    if (durationMs == 0L && format.containsKey(MediaFormat.KEY_DURATION)) {
                        durationMs = format.getLongSafe(MediaFormat.KEY_DURATION) / 1000L
                    }
                    if (format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        extractorVideoBitrate = format.getLongSafe(MediaFormat.KEY_BIT_RATE)
                    }
                    if (format.containsKey(MediaFormat.KEY_FRAME_RATE)) {
                        extractorFps = format.getFloatOrIntSafe(MediaFormat.KEY_FRAME_RATE)
                    }
                    if (format.containsKey(MediaFormat.KEY_COLOR_TRANSFER)) {
                        colorTransfer = format.getIntSafe(MediaFormat.KEY_COLOR_TRANSFER)
                    }
                } else if (mime.startsWith("audio/") && !hasAudio) {
                    hasAudio = true
                    audioMime = mime
                    if (format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        extractorAudioBitrate = format.getLongSafe(MediaFormat.KEY_BIT_RATE)
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to MediaMetadataRetriever
        } finally {
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }

        val retriever = MediaMetadataRetriever()
        var retrieverTotalBitrate = 0L
        var retrieverCaptureFps = 0f
        var retrieverFrameCount = 0L
        var retrieverColorTransfer = 0
        var thumbnail: Bitmap? = null

        try {
            retriever.setDataSource(context, uri)
            if (rawWidth <= 0) {
                rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            }
            if (rawHeight <= 0) {
                rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            }
            if (rotation == 0) {
                rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            }
            if (durationMs <= 0L) {
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            }
            retrieverTotalBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            retrieverCaptureFps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f
            retrieverFrameCount = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toLongOrNull() ?: 0L

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                retrieverColorTransfer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER)?.toIntOrNull() ?: 0
            }
            val retrieverHasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
            if (!hasAudio && retrieverHasAudio.equals("yes", ignoreCase = true)) {
                hasAudio = true
            }

            // Scaled thumbnail strictly for UI preview card — never used in transcoding pipeline
            thumbnail = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 480, 480)
                } else {
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
            } catch (_: Exception) {
                null
            }
        } catch (e: Exception) {
            throw IllegalStateException("Unable to inspect video metadata: ${e.localizedMessage ?: "Unreadable file"}", e)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        if (rawWidth <= 0 || rawHeight <= 0) {
            throw IllegalStateException("No readable video track found in the selected file.")
        }

        val normalizedRotation = ((rotation % 360) + 360) % 360
        val (displayW, displayH) = if (normalizedRotation == 90 || normalizedRotation == 270) {
            rawHeight to rawWidth
        } else {
            rawWidth to rawHeight
        }

        val durationSec = (durationMs / 1000.0).coerceAtLeast(0.001)
        val estimatedAudioBps = if (hasAudio) {
            if (extractorAudioBitrate > 0L) extractorAudioBitrate else 128_000L
        } else {
            0L
        }

        // Priority 1: MediaFormat.KEY_BIT_RATE
        // Priority 2: METADATA_KEY_BITRATE - audio bitrate
        // Priority 3: (fileSize * 8) / durationSeconds - audio bitrate
        val calculatedTotalBps = if (fileSizeBytes > 0L && durationMs > 0L) {
            ((fileSizeBytes * 8.0) / durationSec).toLong()
        } else 0L

        val totalBitrateBps = when {
            retrieverTotalBitrate > 0L -> retrieverTotalBitrate
            calculatedTotalBps > 0L -> calculatedTotalBps
            extractorVideoBitrate > 0L -> extractorVideoBitrate + estimatedAudioBps
            else -> 0L
        }

        val videoBitrateBps = when {
            extractorVideoBitrate > 0L -> extractorVideoBitrate
            retrieverTotalBitrate > estimatedAudioBps -> retrieverTotalBitrate - estimatedAudioBps
            calculatedTotalBps > estimatedAudioBps -> calculatedTotalBps - estimatedAudioBps
            calculatedTotalBps > 0L -> calculatedTotalBps
            else -> 0L
        }.coerceAtLeast(10_000L)

        // Priority 1: MediaFormat.KEY_FRAME_RATE
        // Priority 2: METADATA_KEY_CAPTURE_FRAMERATE
        // Priority 3: METADATA_KEY_VIDEO_FRAME_COUNT / durationSeconds
        val exactFps = when {
            extractorFps > 0.5f -> extractorFps
            retrieverCaptureFps > 0.5f -> retrieverCaptureFps
            retrieverFrameCount > 0L && durationMs > 0L -> (retrieverFrameCount / durationSec).toFloat()
            else -> 30f
        }.coerceIn(1f, 240f)

        val effectiveColorTransfer = if (colorTransfer != 0) colorTransfer else retrieverColorTransfer
        val isHdr = effectiveColorTransfer == MediaFormat.COLOR_TRANSFER_ST2084 ||
            effectiveColorTransfer == MediaFormat.COLOR_TRANSFER_HLG
        val hdrLabel = when (effectiveColorTransfer) {
            MediaFormat.COLOR_TRANSFER_ST2084 -> "HDR10 (PQ)"
            MediaFormat.COLOR_TRANSFER_HLG -> "HDR (HLG)"
            else -> "SDR"
        }

        VideoMetadata(
            uri = uri,
            displayName = displayName,
            fileSizeBytes = fileSizeBytes,
            durationMs = durationMs,
            rawWidth = rawWidth,
            rawHeight = rawHeight,
            rotationDegrees = normalizedRotation,
            displayWidth = displayW,
            displayHeight = displayH,
            videoBitrateBps = videoBitrateBps,
            totalBitrateBps = totalBitrateBps,
            audioBitrateBps = estimatedAudioBps,
            fpsExact = exactFps,
            fpsRounded = exactFps.roundToInt().coerceAtLeast(1),
            videoMimeType = videoMime,
            videoCodecLabel = FormatUtils.friendlyVideoCodecName(videoMime),
            hasAudio = hasAudio,
            audioMimeType = audioMime,
            audioCodecLabel = if (hasAudio) FormatUtils.friendlyAudioCodecName(audioMime) else null,
            isHdr = isHdr,
            hdrLabel = hdrLabel,
            thumbnail = thumbnail
        )
    }

    private fun queryNameAndSize(uri: Uri): Pair<String, Long> {
        var name = "video.mp4"
        var size = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return name to size
    }

    private fun querySizeViaDescriptor(uri: Uri): Long {
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length.coerceAtLeast(0L)
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun MediaFormat.getIntSafe(key: String): Int =
        try {
            if (containsKey(key)) getInteger(key) else 0
        } catch (_: Exception) {
            0
        }

    private fun MediaFormat.getLongSafe(key: String): Long =
        try {
            if (containsKey(key)) getLong(key) else 0L
        } catch (_: Exception) {
            try {
                if (containsKey(key)) getInteger(key).toLong() else 0L
            } catch (_: Exception) {
                0L
            }
        }

    private fun MediaFormat.getFloatOrIntSafe(key: String): Float =
        try {
            getFloat(key)
        } catch (_: Exception) {
            try {
                getInteger(key).toFloat()
            } catch (_: Exception) {
                0f
            }
        }
}
