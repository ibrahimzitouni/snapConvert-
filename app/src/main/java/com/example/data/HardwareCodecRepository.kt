package com.example.data

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.DefaultMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
class HardwareCodecRepository {

    companion object {
        private val SOFTWARE_PREFIXES = listOf(
            "c2.android.",
            "omx.google.",
            "c2.google.",
            "omx.ffmpeg."
        )

        private val QUALCOMM_PREFIXES = listOf(
            "c2.qti.",
            "omx.qcom."
        )

        fun isStrictHardwareCodec(info: MediaCodecInfo): Boolean {
            val lowerName = info.name.lowercase()
            if (SOFTWARE_PREFIXES.any { lowerName.startsWith(it) }) return false
            if (!info.isHardwareAccelerated) return false
            if (info.isSoftwareOnly) return false
            return true
        }

        fun isQualcommCodec(name: String): Boolean {
            val lower = name.lowercase()
            return QUALCOMM_PREFIXES.any { lower.startsWith(it) }
        }

        fun codecPriorityScore(info: MediaCodecInfo): Int {
            val lower = info.name.lowercase()
            return when {
                lower.startsWith("c2.qti.") -> 0
                lower.startsWith("omx.qcom.") -> 1
                info.isVendor -> 2
                else -> 3
            }
        }
    }

    suspend fun discoverHardwareEncoders(): List<HardwareCodecInfo> = withContext(Dispatchers.IO) {
        val muxerSupportedMimes = try {
            DefaultMuxer.Factory()
                .getSupportedSampleMimeTypes(C.TRACK_TYPE_VIDEO)
                .map { it.lowercase() }
                .toSet()
        } catch (_: Exception) {
            setOf(MimeTypes.VIDEO_H265, MimeTypes.VIDEO_H264, MimeTypes.VIDEO_AV1, MimeTypes.VIDEO_MP4V)
        }

        val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        val bestByMime = linkedMapOf<String, HardwareCodecInfo>()

        for (info in codecList.codecInfos) {
            if (!info.isEncoder) continue
            if (!isStrictHardwareCodec(info)) continue

            for (mime in info.supportedTypes) {
                val normalizedMime = mime.lowercase()
                if (!normalizedMime.startsWith("video/")) continue
                if (normalizedMime !in muxerSupportedMimes) continue

                val family = mapMimeToFamily(normalizedMime)
                if (family == VideoCodecFamily.OTHER) continue

                val caps = try {
                    info.getCapabilitiesForType(mime)
                } catch (_: Exception) {
                    continue
                }
                val videoCaps = caps.videoCapabilities ?: continue
                val encoderCaps = caps.encoderCapabilities

                val bitrateRange = videoCaps.bitrateRange
                val minBitrate = bitrateRange.lower.coerceAtLeast(16_000)
                val maxBitrate = bitrateRange.upper.coerceAtLeast(minBitrate + 1_000_000)

                val supports10Bit = supportsTenBitProfile(normalizedMime, caps)
                val supportsVbr = encoderCaps?.isBitrateModeSupported(
                    MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
                ) ?: true
                val supportsCbr = encoderCaps?.isBitrateModeSupported(
                    MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
                ) ?: false

                val candidate = HardwareCodecInfo(
                    codecFamily = family,
                    displayName = family.displayName,
                    mimeType = normalizedMime,
                    componentName = info.name,
                    isQualcomm = isQualcommCodec(info.name),
                    minBitrateBps = minBitrate,
                    maxBitrateBps = maxBitrate,
                    maxWidth = videoCaps.supportedWidths.upper,
                    maxHeight = videoCaps.supportedHeights.upper,
                    widthAlignment = videoCaps.widthAlignment.coerceAtLeast(2),
                    heightAlignment = videoCaps.heightAlignment.coerceAtLeast(2),
                    supports10BitHdr = supports10Bit,
                    supportsVbr = supportsVbr,
                    supportsCbr = supportsCbr
                )

                val existing = bestByMime[normalizedMime]
                if (existing == null || compareCandidates(candidate, existing) < 0) {
                    bestByMime[normalizedMime] = candidate
                }
            }
        }

        // Order: HEVC (default) -> AVC -> AV1 -> VP9 -> others
        val familyOrder = listOf(
            VideoCodecFamily.HEVC,
            VideoCodecFamily.AVC,
            VideoCodecFamily.AV1,
            VideoCodecFamily.VP9,
            VideoCodecFamily.MPEG4
        )
        bestByMime.values.sortedWith(
            compareBy<HardwareCodecInfo> { familyOrder.indexOf(it.codecFamily).let { idx -> if (idx == -1) 99 else idx } }
                .thenBy { if (it.isQualcomm) 0 else 1 }
                .thenBy { it.componentName }
        )
    }

    private fun compareCandidates(a: HardwareCodecInfo, b: HardwareCodecInfo): Int {
        val aScore = if (a.componentName.lowercase().startsWith("c2.qti.")) 0
        else if (a.componentName.lowercase().startsWith("omx.qcom.")) 1
        else 2
        val bScore = if (b.componentName.lowercase().startsWith("c2.qti.")) 0
        else if (b.componentName.lowercase().startsWith("omx.qcom.")) 1
        else 2
        if (aScore != bScore) return aScore - bScore
        if (a.supports10BitHdr != b.supports10BitHdr) return if (a.supports10BitHdr) -1 else 1
        return b.maxBitrateBps.compareTo(a.maxBitrateBps)
    }

    private fun mapMimeToFamily(mime: String): VideoCodecFamily = when (mime) {
        MimeTypes.VIDEO_H265, "video/hevc" -> VideoCodecFamily.HEVC
        MimeTypes.VIDEO_H264, "video/avc" -> VideoCodecFamily.AVC
        MimeTypes.VIDEO_AV1, "video/av01" -> VideoCodecFamily.AV1
        MimeTypes.VIDEO_VP9, "video/x-vnd.on2.vp9" -> VideoCodecFamily.VP9
        MimeTypes.VIDEO_MP4V, "video/mp4v-es" -> VideoCodecFamily.MPEG4
        else -> VideoCodecFamily.OTHER
    }

    private fun supportsTenBitProfile(
        mime: String,
        caps: MediaCodecInfo.CodecCapabilities
    ): Boolean {
        val profiles = caps.profileLevels ?: return false
        return when (mime) {
            MimeTypes.VIDEO_H265 -> profiles.any {
                it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                    it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus)
            }
            MimeTypes.VIDEO_AV1 -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    profiles.any {
                        it.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10 ||
                            it.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10 ||
                            it.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10Plus
                    }
                } else false
            }
            MimeTypes.VIDEO_VP9 -> profiles.any {
                it.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2 ||
                    it.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                        it.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR10Plus)
            }
            else -> false
        }
    }
}
