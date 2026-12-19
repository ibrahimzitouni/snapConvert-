package com.example.data

import android.graphics.Bitmap
import android.net.Uri

enum class VideoCodecFamily(val shortLabel: String, val displayName: String, val mimeType: String) {
    HEVC("H.265", "H.265 (HEVC)", "video/hevc"),
    AVC("H.264", "H.264 (AVC)", "video/avc"),
    AV1("AV1", "AV1", "video/av01"),
    VP9("VP9", "VP9", "video/x-vnd.on2.vp9"),
    MPEG4("MPEG-4", "MPEG-4", "video/mp4v-es"),
    OTHER("Other", "Video", "video/mp4")
}

data class HardwareCodecInfo(
    val codecFamily: VideoCodecFamily,
    val displayName: String,
    val mimeType: String,
    val componentName: String,
    val isQualcomm: Boolean,
    val minBitrateBps: Int,
    val maxBitrateBps: Int,
    val maxWidth: Int,
    val maxHeight: Int,
    val widthAlignment: Int,
    val heightAlignment: Int,
    val supports10BitHdr: Boolean,
    val supportsVbr: Boolean,
    val supportsCbr: Boolean
)

data class VideoMetadata(
    val uri: Uri,
    val displayName: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val rawWidth: Int,
    val rawHeight: Int,
    val rotationDegrees: Int,
    val displayWidth: Int,
    val displayHeight: Int,
    val videoBitrateBps: Long,
    val totalBitrateBps: Long,
    val audioBitrateBps: Long,
    val fpsExact: Float,
    val fpsRounded: Int,
    val videoMimeType: String,
    val videoCodecLabel: String,
    val hasAudio: Boolean,
    val audioMimeType: String?,
    val audioCodecLabel: String?,
    val isHdr: Boolean,
    val hdrLabel: String,
    val thumbnail: Bitmap?
) {
    val shortSidePx: Int get() = minOf(displayWidth, displayHeight)
    val longSidePx: Int get() = maxOf(displayWidth, displayHeight)
    val isPortrait: Boolean get() = displayHeight > displayWidth
    val durationSeconds: Double get() = (durationMs / 1000.0).coerceAtLeast(0.001)
}

enum class ResolutionPreset(val label: String, val shortSidePx: Int?) {
    ORIGINAL("Original", null),
    UHD_4K("4K", 2160),
    QHD_1440P("1440p", 1440),
    FHD_1080P("1080p", 1080),
    HD_720P("720p", 720),
    SD_480P("480p", 480),
    LOW_360P("360p", 360)
}

enum class BitrateModeOption(val label: String) {
    VBR("VBR"),
    CBR("CBR")
}

enum class HdrHandlingOption(val label: String) {
    TONE_MAP_TO_SDR("Tone-Map SDR"),
    KEEP_HDR("Keep 10-bit HDR")
}

data class AlignedDimensions(
    val width: Int,
    val height: Int,
    val targetShortSide: Int?
)

data class ConversionRequest(
    val sourceUri: Uri,
    val sourceMetadata: VideoMetadata,
    val targetCodec: HardwareCodecInfo,
    val targetResolution: ResolutionPreset,
    val targetDimensions: AlignedDimensions,
    val targetFps: Int,
    val targetVideoBitrateBps: Int,
    val bitrateMode: BitrateModeOption,
    val removeAudio: Boolean,
    val hdrHandling: HdrHandlingOption
)

data class ConversionResult(
    val outputUri: Uri,
    val outputFileName: String,
    val sourceMetadata: VideoMetadata,
    val outputSizeBytes: Long,
    val outputWidth: Int,
    val outputHeight: Int,
    val outputFps: Int,
    val outputBitrateBps: Long,
    val outputCodecLabel: String,
    val encoderComponentName: String,
    val audioRemoved: Boolean,
    val elapsedMs: Long,
    val averageSpeedMultiplier: Float
)

data class ConversionProgressState(
    val percent: Int = 0,
    val elapsedMs: Long = 0L,
    val estimatedRemainingMs: Long? = null,
    val speedMultiplier: Float = 0f,
    val encoderComponentName: String = "",
    val codecLabel: String = "",
    val stageText: String = "",
    val isSaving: Boolean = false
)
