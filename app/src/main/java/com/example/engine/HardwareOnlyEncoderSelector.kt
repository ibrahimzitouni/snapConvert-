package com.example.engine

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EncoderSelector
import com.example.data.HardwareCodecRepository
import com.google.common.collect.ImmutableList

/**
 * Strictly hardware-only video EncoderSelector with zero software fallback.
 *
 * Qualcomm hardware encoders (c2.qti.*, OMX.qcom.*) are always prioritized first
 * for Snapdragon 8s Gen 4 (SM8735 / Adreno 825) throughput.
 */
@OptIn(UnstableApi::class)
class HardwareOnlyEncoderSelector(
    private val requiredMimeType: String,
    private val preferredComponentName: String?
) : EncoderSelector {

    override fun selectEncoderInfos(mimeType: String): ImmutableList<MediaCodecInfo> {
        val targetMime = mimeType.lowercase()
        val reqMime = requiredMimeType.lowercase()
        // Only allow the exact MIME type the user requested (never silently swap codecs)
        if (targetMime != reqMime) {
            return ImmutableList.of()
        }

        val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        val candidates = codecList.codecInfos
            .filter { info ->
                info.isEncoder &&
                    HardwareCodecRepository.isStrictHardwareCodec(info) &&
                    info.supportedTypes.any { it.equals(targetMime, ignoreCase = true) }
            }
            .sortedWith(
                compareBy<MediaCodecInfo> { info ->
                    if (!preferredComponentName.isNullOrBlank() &&
                        info.name.equals(preferredComponentName, ignoreCase = true)
                    ) {
                        -1
                    } else {
                        HardwareCodecRepository.codecPriorityScore(info)
                    }
                }.thenBy { it.name }
            )

        // If user explicitly bound a specific hardware component, honor it strictly first.
        val exactMatch = if (!preferredComponentName.isNullOrBlank()) {
            candidates.filter { it.name.equals(preferredComponentName, ignoreCase = true) }
        } else {
            emptyList()
        }

        val finalSelection = if (exactMatch.isNotEmpty()) exactMatch else candidates
        return ImmutableList.copyOf(finalSelection)
    }

    /**
     * Checks ahead of launching Transformer whether a strict hardware encoder exists
     * for the requested configuration, so we can fail loudly with a clear reason.
     */
    fun verifyAvailableHardwareEncoder(): MediaCodecInfo? {
        val list = selectEncoderInfos(requiredMimeType)
        return list.firstOrNull()
    }
}
