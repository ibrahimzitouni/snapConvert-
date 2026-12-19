package com.example.data

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.DefaultMuxer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

object FormatUtils {

    @OptIn(UnstableApi::class)
    private val mp4SupportedAudioMimes: Set<String> by lazy {
        try {
            DefaultMuxer.Factory()
                .getSupportedSampleMimeTypes(C.TRACK_TYPE_AUDIO)
                .map { it.lowercase(Locale.US) }
                .toSet()
        } catch (_: Exception) {
            setOf(
                "audio/mp4a-latm",
                "audio/mp4a",
                "audio/opus",
                "audio/mpeg",
                "audio/ac3",
                "audio/eac3",
                "audio/ac4"
            )
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L).toDouble()
        return when {
            safe >= 1_000_000_000.0 -> String.format(Locale.US, "%.2f GB", safe / 1_073_741_824.0)
            safe >= 1_048_576.0 -> {
                val mb = safe / 1_048_576.0
                if (mb >= 100.0) String.format(Locale.US, "%.0f MB", mb)
                else String.format(Locale.US, "%.1f MB", mb)
            }
            safe >= 1024.0 -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
            else -> "${bytes.coerceAtLeast(0L)} B"
        }
    }

    fun formatBitrate(bps: Long): String {
        val safe = bps.coerceAtLeast(0L)
        return when {
            safe >= 1_000_000L -> {
                val mbps = safe / 1_000_000.0
                if (mbps >= 10.0) String.format(Locale.US, "%.1f Mbps", mbps)
                else String.format(Locale.US, "%.2f Mbps", mbps)
            }
            safe >= 1_000L -> "${(safe / 1_000.0).roundToInt()} kbps"
            else -> "$safe bps"
        }
    }

    fun formatBitrateCompact(bps: Long): String {
        val safe = bps.coerceAtLeast(0L)
        return when {
            safe >= 1_000_000L -> String.format(Locale.US, "%.2f Mbps", safe / 1_000_000.0)
            else -> "${(safe / 1_000.0).roundToInt()} kbps"
        }
    }

    fun formatFps(fps: Float): String {
        val rounded = fps.roundToInt()
        return if (abs(fps - rounded) < 0.08f) {
            "$rounded"
        } else {
            String.format(Locale.US, "%.2f", fps)
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatElapsedSeconds(elapsedMs: Long): String {
        val seconds = elapsedMs / 1000.0
        return when {
            seconds < 60.0 -> String.format(Locale.US, "%.1fs", seconds)
            else -> formatDuration(elapsedMs)
        }
    }

    fun formatSavingsPercent(originalBytes: Long, newBytes: Long): String {
        if (originalBytes <= 0L) return "0%"
        val pct = ((newBytes - originalBytes).toDouble() / originalBytes.toDouble()) * 100.0
        return if (pct <= 0.0) {
            String.format(Locale.US, "%.1f%%", pct)
        } else {
            String.format(Locale.US, "+%.1f%%", pct)
        }
    }

    fun estimateOutputSizeBytes(
        durationMs: Long,
        targetVideoBitrateBps: Long,
        sourceAudioBitrateBps: Long,
        hasAudio: Boolean,
        removeAudio: Boolean
    ): Long {
        val durationSec = (durationMs / 1000.0).coerceAtLeast(0.0)
        val effectiveAudioBps = if (hasAudio && !removeAudio) {
            sourceAudioBitrateBps.coerceAtLeast(96_000L)
        } else {
            0L
        }
        val mediaBytes = ((targetVideoBitrateBps.coerceAtLeast(0L) + effectiveAudioBps) * durationSec) / 8.0
        return (mediaBytes * 1.015 + 16_384.0).toLong().coerceAtLeast(0L)
    }

    fun computeAlignedDimensions(
        displayWidth: Int,
        displayHeight: Int,
        preset: ResolutionPreset,
        widthAlignment: Int = 2,
        heightAlignment: Int = 2
    ): AlignedDimensions {
        val safeWAlign = widthAlignment.coerceAtLeast(2)
        val safeHAlign = heightAlignment.coerceAtLeast(2)
        val shortSide = minOf(displayWidth, displayHeight)
        val targetShort = preset.shortSidePx

        if (targetShort == null || shortSide <= 0 || targetShort >= shortSide) {
            return AlignedDimensions(
                width = alignEven(displayWidth, 2),
                height = alignEven(displayHeight, 2),
                targetShortSide = null
            )
        }

        val scale = targetShort.toDouble() / shortSide.toDouble()
        val rawScaledW = displayWidth * scale
        val rawScaledH = displayHeight * scale
        val alignedW = alignNearest(rawScaledW, safeWAlign).coerceAtLeast(safeWAlign * 8)
        val alignedH = alignNearest(rawScaledH, safeHAlign).coerceAtLeast(safeHAlign * 8)
        val effectiveShort = minOf(alignedW, alignedH)

        return AlignedDimensions(
            width = alignedW,
            height = alignedH,
            targetShortSide = effectiveShort
        )
    }

    private fun alignNearest(value: Double, alignment: Int): Int {
        val a = alignment.coerceAtLeast(2)
        return ((value / a).roundToInt() * a).coerceAtLeast(a)
    }

    private fun alignEven(value: Int, alignment: Int): Int {
        val a = alignment.coerceAtLeast(2)
        return ((value + a / 2) / a * a).coerceAtLeast(a)
    }

    fun bitrateToSlider(bitrateBps: Long, minBps: Long, maxBps: Long): Float {
        val lo = minBps.coerceAtLeast(10_000L).toDouble()
        val hi = maxBps.coerceAtLeast(minBps + 10_000L).toDouble()
        val clamped = bitrateBps.toDouble().coerceIn(lo, hi)
        return ((ln(clamped) - ln(lo)) / (ln(hi) - ln(lo))).toFloat().coerceIn(0f, 1f)
    }

    fun sliderToBitrate(fraction: Float, minBps: Long, maxBps: Long): Int {
        val lo = minBps.coerceAtLeast(10_000L).toDouble()
        val hi = maxBps.coerceAtLeast(minBps + 10_000L).toDouble()
        val t = fraction.toDouble().coerceIn(0.0, 1.0)
        val raw = exp(ln(lo) + t * (ln(hi) - ln(lo)))
        val snapped = when {
            raw >= 10_000_000 -> (raw / 250_000.0).roundToInt() * 250_000.0
            raw >= 2_000_000 -> (raw / 100_000.0).roundToInt() * 100_000.0
            raw >= 500_000 -> (raw / 50_000.0).roundToInt() * 50_000.0
            else -> (raw / 10_000.0).roundToInt() * 10_000.0
        }
        return snapped.toLong().coerceIn(minBps, maxBps).toInt()
    }

    fun sanitizeFileNameBase(displayName: String): String {
        val withoutExt = displayName.substringBeforeLast('.')
        return withoutExt
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .take(48)
            .ifBlank { "video" }
    }

    fun friendlyVideoCodecName(mime: String?): String = when (mime?.lowercase(Locale.US)) {
        "video/hevc" -> "H.265 (HEVC)"
        "video/avc" -> "H.264 (AVC)"
        "video/av01" -> "AV1"
        "video/x-vnd.on2.vp9" -> "VP9"
        "video/x-vnd.on2.vp8" -> "VP8"
        "video/mp4v-es" -> "MPEG-4"
        "video/3gpp" -> "H.263"
        else -> mime?.removePrefix("video/")?.uppercase(Locale.US) ?: "Unknown"
    }

    fun friendlyAudioCodecName(mime: String?): String = when (mime?.lowercase(Locale.US)) {
        "audio/mp4a-latm" -> "AAC"
        "audio/opus" -> "Opus"
        "audio/vorbis" -> "Vorbis"
        "audio/flac" -> "FLAC"
        "audio/ac3" -> "AC-3"
        "audio/eac3" -> "E-AC-3"
        "audio/mpeg" -> "MP3"
        "audio/raw" -> "PCM"
        null -> "None"
        else -> mime.removePrefix("audio/").uppercase(Locale.US)
    }

    fun isMp4AudioPassthroughCompatible(audioMime: String?): Boolean {
        val normalized = audioMime?.lowercase(Locale.US) ?: return true
        return normalized in mp4SupportedAudioMimes
    }
}
