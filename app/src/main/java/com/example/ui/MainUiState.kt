package com.example.ui

import com.example.data.AlignedDimensions
import com.example.data.BitrateModeOption
import com.example.data.ConversionProgressState
import com.example.data.ConversionResult
import com.example.data.FormatUtils
import com.example.data.HardwareCodecInfo
import com.example.data.HdrHandlingOption
import com.example.data.ResolutionPreset
import com.example.data.VideoMetadata

sealed interface AppScreen {
    data object Home : AppScreen
    data object Config : AppScreen
    data object Converting : AppScreen
    data object Result : AppScreen
}

data class ErrorDialogState(
    val title: String,
    val message: String
)

data class ConversionConfig(
    val metadata: VideoMetadata,
    val selectedCodec: HardwareCodecInfo,
    val selectedResolution: ResolutionPreset,
    val alignedDimensions: AlignedDimensions,
    val targetFps: Int,
    val targetVideoBitrateBps: Int,
    val bitrateMode: BitrateModeOption,
    val removeAudio: Boolean,
    val hdrHandling: HdrHandlingOption
) {
    val minSelectableBitrateBps: Long
        get() = maxOf(50_000L, selectedCodec.minBitrateBps.toLong())

    val maxSelectableBitrateBps: Long
        get() {
            val upper = maxOf(metadata.videoBitrateBps, targetVideoBitrateBps.toLong(), 500_000L)
            return minOf(selectedCodec.maxBitrateBps.toLong(), upper)
                .coerceAtLeast(minSelectableBitrateBps + 10_000L)
        }

    val estimatedOutputBytes: Long
        get() = FormatUtils.estimateOutputSizeBytes(
            durationMs = metadata.durationMs,
            targetVideoBitrateBps = targetVideoBitrateBps.toLong(),
            sourceAudioBitrateBps = metadata.audioBitrateBps,
            hasAudio = metadata.hasAudio,
            removeAudio = removeAudio
        )

    val effectiveHdrHandling: HdrHandlingOption
        get() = if (metadata.isHdr && selectedCodec.supports10BitHdr) {
            hdrHandling
        } else {
            HdrHandlingOption.TONE_MAP_TO_SDR
        }
}

data class MainUiState(
    val screen: AppScreen = AppScreen.Home,
    val isScanningCodecs: Boolean = true,
    val availableCodecs: List<HardwareCodecInfo> = emptyList(),
    val isInspectingVideo: Boolean = false,
    val config: ConversionConfig? = null,
    val progress: ConversionProgressState = ConversionProgressState(),
    val result: ConversionResult? = null,
    val errorDialog: ErrorDialogState? = null
)
