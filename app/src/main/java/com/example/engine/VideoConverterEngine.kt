package com.example.engine

import android.content.Context
import android.media.MediaCodecInfo
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Clock
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultAssetLoaderFactory
import androidx.media3.transformer.DefaultDecoderFactory
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.DefaultMuxer
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.BitrateModeOption
import com.example.data.ConversionProgressState
import com.example.data.ConversionRequest
import com.example.data.FormatUtils
import com.example.data.HdrHandlingOption
import java.io.File
import kotlin.math.roundToInt

/**
 * Executes the strict zero-copy hardware pipeline:
 * MediaExtractor -> Hardware Decoder -> GPU Surface (OpenGL ES) -> Hardware Encoder -> InAppMp4Muxer
 */
@OptIn(UnstableApi::class)
class VideoConverterEngine(private val context: Context) {

    data class ExportStats(
        val encoderName: String,
        val outputWidth: Int,
        val outputHeight: Int,
        val outputFps: Int,
        val averageVideoBitrateBps: Long?,
        val elapsedMs: Long,
        val avgSpeed: Float
    )

    interface Callbacks {
        fun onProgress(state: ConversionProgressState)
        fun onCompleted(outputFile: File, stats: ExportStats)
        fun onError(title: String, message: String)
        fun onCancelled()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var transformer: Transformer? = null
    private var activeTempFile: File? = null
    private var pollingRunnable: Runnable? = null
    private var isCancelled = false
    private var startElapsedRealtimeMs = 0L

    private val hardwareDecoderSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        val defaultDecoders = MediaCodecSelector.DEFAULT.getDecoderInfos(
            mimeType,
            requiresSecureDecoder,
            requiresTunnelingDecoder
        )
        val hardwareOnly = defaultDecoders.filter { codecInfo ->
            val lower = codecInfo.name.lowercase()
            codecInfo.hardwareAccelerated &&
                !codecInfo.softwareOnly &&
                !lower.startsWith("c2.android.") &&
                !lower.startsWith("omx.google.") &&
                !lower.startsWith("c2.google.")
        }
        val pool = if (hardwareOnly.isNotEmpty()) hardwareOnly else {
            if (mimeType.startsWith("video/", ignoreCase = true)) emptyList() else defaultDecoders
        }
        pool.sortedWith(
            compareBy<androidx.media3.exoplayer.mediacodec.MediaCodecInfo> { info ->
                val lower = info.name.lowercase()
                when {
                    lower.startsWith("c2.qti.") -> 0
                    lower.startsWith("omx.qcom.") -> 1
                    else -> 2
                }
            }.thenBy { it.name }
        )
    }

    fun start(request: ConversionRequest, callbacks: Callbacks) {
        mainHandler.post {
            stopInternal()
            isCancelled = false

            // 1. Verify strict hardware encoder availability BEFORE starting Transformer.
            val encoderSelector = HardwareOnlyEncoderSelector(
                requiredMimeType = request.targetCodec.mimeType,
                preferredComponentName = request.targetCodec.componentName
            )
            val verifiedEncoder = encoderSelector.verifyAvailableHardwareEncoder()
            if (verifiedEncoder == null) {
                callbacks.onError(
                    "Hardware Encoder Unavailable",
                    "No hardware-accelerated encoder supports ${request.targetCodec.displayName} " +
                        "(${request.targetCodec.componentName}). Software fallback is strictly disabled."
                )
                return@post
            }

            // 2. Orientation-aware validation against hardware encoder limits.
            val targetW = request.targetDimensions.width
            val targetH = request.targetDimensions.height
            val targetLong = maxOf(targetW, targetH)
            val targetShort = minOf(targetW, targetH)
            val maxLong = maxOf(request.targetCodec.maxWidth, request.targetCodec.maxHeight)
            val maxShort = minOf(request.targetCodec.maxWidth, request.targetCodec.maxHeight)
            if (targetLong > maxLong || targetShort > maxShort) {
                callbacks.onError(
                    "Unsupported Resolution",
                    "${targetW}×${targetH} exceeds ${request.targetCodec.componentName} hardware limit " +
                        "(${request.targetCodec.maxWidth}×${request.targetCodec.maxHeight})."
                )
                return@post
            }

            // 3. Create fast local temp file inside cacheDir for random-access MP4 muxing.
            val cacheDir = File(context.cacheDir, "transcode_tmp").apply { mkdirs() }
            val tempFile = File(cacheDir, "snap_${System.currentTimeMillis()}.mp4")
            activeTempFile = tempFile

            // 4. Configure bitrate mode & let Media3 DefaultEncoderFactory handle max offline throughput
            //    with its built-in Qualcomm operating-rate overflow protection.
            val bitrateModeInt = when {
                request.bitrateMode == BitrateModeOption.CBR && request.targetCodec.supportsCbr ->
                    MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
                else -> MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
            }

            val clampedBitrate = request.targetVideoBitrateBps.coerceIn(
                request.targetCodec.minBitrateBps,
                request.targetCodec.maxBitrateBps
            )

            val iFrameIntervalSec = if (request.targetFps <= 5) 1f else 2f

            val videoEncoderSettings = VideoEncoderSettings.Builder()
                .setBitrate(clampedBitrate)
                .setBitrateMode(bitrateModeInt)
                .setiFrameIntervalSeconds(iFrameIntervalSec)
                .build()

            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setVideoEncoderSelector(encoderSelector)
                .setRequestedVideoEncoderSettings(videoEncoderSettings)
                .setEnableFallback(false)
                .build()

            val decoderFactory = DefaultDecoderFactory.Builder(context)
                .setMediaCodecSelector(hardwareDecoderSelector)
                .setEnableDecoderFallback(false)
                .build()

            // 5. Build GPU-only OpenGL ES video effects list using exact encoder-aligned dimensions.
            val videoEffects = mutableListOf<Effect>()

            if (request.targetFps < request.sourceMetadata.fpsRounded) {
                videoEffects.add(FrameDropEffect.createDefaultFrameDropEffect(request.targetFps.toFloat()))
            }

            val targetShortSide = request.targetDimensions.targetShortSide
            if (targetShortSide != null && targetShortSide < request.sourceMetadata.shortSidePx) {
                videoEffects.add(
                    Presentation.createForWidthAndHeight(
                        targetW,
                        targetH,
                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                    )
                )
            }

            // Force the GPU Surface -> hardware encoder path so Media3 does not transmux
            // and ignore target bitrate when resolution, FPS, codec, and HDR match source.
            if (videoEffects.isEmpty()) {
                videoEffects.add(ScaleAndRotateTransformation.Builder().build())
            }

            val effects = Effects(/* audioProcessors = */ emptyList(), videoEffects)

            // 6. Media item & audio handling (passthrough by default, optional mute/remove)
            val includeAudio = request.sourceMetadata.hasAudio && !request.removeAudio
            val audioCompatible = FormatUtils.isMp4AudioPassthroughCompatible(request.sourceMetadata.audioMimeType)
            val mediaItem = MediaItem.fromUri(request.sourceUri)
            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(effects)
                .setRemoveAudio(!includeAudio)
                .build()

            // 7. Always tone-map on GPU for 8-bit encoders (no-op for SDR inputs, prevents crashes on undetected HDR)
            val hdrMode = when {
                !request.targetCodec.supports10BitHdr ->
                    Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
                request.sourceMetadata.isHdr && request.hdrHandling == HdrHandlingOption.TONE_MAP_TO_SDR ->
                    Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
                else -> Composition.HDR_MODE_KEEP_HDR
            }

            val trackTypes = if (includeAudio) {
                setOf(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO)
            } else {
                setOf(C.TRACK_TYPE_VIDEO)
            }
            val sequence = EditedMediaItemSequence.Builder(trackTypes)
                .addItem(editedMediaItem)
                .build()

            val composition = Composition.Builder(sequence)
                .setHdrMode(hdrMode)
                .build()

            val assetLoaderFactory = DefaultAssetLoaderFactory(
                context,
                decoderFactory,
                Clock.DEFAULT,
                /* logSessionId = */ null
            )

            // 8. Build Transformer enforcing output MIME type & DefaultMuxer (InAppMp4Muxer in Media3 1.11.0).
            val transformerBuilder = Transformer.Builder(context)
                .setVideoMimeType(request.targetCodec.mimeType)
                .setEncoderFactory(encoderFactory)
                .setAssetLoaderFactory(assetLoaderFactory)
                .setMuxerFactory(DefaultMuxer.Factory())
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopPolling()
                        if (isCancelled) {
                            deleteTempFile()
                            callbacks.onCancelled()
                            return
                        }
                        val elapsedMs = (SystemClock.elapsedRealtime() - startElapsedRealtimeMs).coerceAtLeast(1L)
                        val resultDurationMs = exportResult.approximateDurationMs
                            .takeIf { it != C.TIME_UNSET && it > 0L }
                            ?: request.sourceMetadata.durationMs.coerceAtLeast(1L)
                        val avgSpeed = (resultDurationMs.toFloat() / elapsedMs.toFloat()).coerceAtLeast(0.1f)
                        val actualEncoderName = exportResult.videoEncoderName ?: verifiedEncoder.name

                        val (actualWidth, actualHeight) = resolveDisplayDimensions(
                            exportResult = exportResult,
                            request = request
                        )
                        val actualFps = if (exportResult.videoFrameCount > 0 && resultDurationMs > 0L) {
                            ((exportResult.videoFrameCount * 1000f) / resultDurationMs.toFloat())
                                .roundToInt()
                                .coerceAtLeast(1)
                        } else {
                            request.targetFps
                        }
                        val actualVideoBitrateBps = exportResult.averageVideoBitrate
                            .takeIf { it != C.RATE_UNSET_INT && it > 0 }
                            ?.toLong()

                        val file = tempFile
                        activeTempFile = null
                        transformer = null
                        callbacks.onCompleted(
                            file,
                            ExportStats(
                                encoderName = actualEncoderName,
                                outputWidth = actualWidth,
                                outputHeight = actualHeight,
                                outputFps = actualFps,
                                averageVideoBitrateBps = actualVideoBitrateBps,
                                elapsedMs = elapsedMs,
                                avgSpeed = avgSpeed
                            )
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        stopPolling()
                        deleteTempFile()
                        transformer = null
                        if (isCancelled) {
                            callbacks.onCancelled()
                            return
                        }
                        val reason = buildFriendlyErrorMessage(request, verifiedEncoder.name, exportException)
                        callbacks.onError("Hardware Conversion Failed", reason)
                    }
                })

            if (includeAudio && !audioCompatible) {
                transformerBuilder.setAudioMimeType(MimeTypes.AUDIO_AAC)
            }

            startElapsedRealtimeMs = SystemClock.elapsedRealtime()
            val builtTransformer = transformerBuilder.build()
            transformer = builtTransformer

            callbacks.onProgress(
                ConversionProgressState(
                    percent = 0,
                    elapsedMs = 0L,
                    estimatedRemainingMs = null,
                    speedMultiplier = 0f,
                    encoderComponentName = verifiedEncoder.name,
                    codecLabel = request.targetCodec.displayName,
                    stageText = "Starting ${verifiedEncoder.name}…"
                )
            )

            try {
                builtTransformer.start(composition, tempFile.absolutePath)
                startProgressPolling(
                    builtTransformer = builtTransformer,
                    sourceDurationMs = request.sourceMetadata.durationMs,
                    encoderName = verifiedEncoder.name,
                    codecLabel = request.targetCodec.displayName,
                    callbacks = callbacks
                )
            } catch (e: Exception) {
                stopPolling()
                deleteTempFile()
                transformer = null
                callbacks.onError(
                    "Unable to Start Hardware Encoder",
                    "Failed to initialize ${verifiedEncoder.name}: ${e.localizedMessage ?: "Unknown error"}"
                )
            }
        }
    }

    fun cancel(onCancelled: (() -> Unit)? = null) {
        mainHandler.post {
            if (transformer == null && activeTempFile == null) {
                onCancelled?.invoke()
                return@post
            }
            isCancelled = true
            stopInternal()
            onCancelled?.invoke()
        }
    }

    fun release() {
        mainHandler.post {
            isCancelled = true
            stopInternal()
        }
    }

    private fun resolveDisplayDimensions(
        exportResult: ExportResult,
        request: ConversionRequest
    ): Pair<Int, Int> {
        val rawW = exportResult.width
        val rawH = exportResult.height
        if (rawW == C.LENGTH_UNSET || rawH == C.LENGTH_UNSET || rawW <= 0 || rawH <= 0) {
            return request.targetDimensions.width to request.targetDimensions.height
        }
        // Transformer encodes portrait videos in landscape with rotation metadata by default.
        return if (request.sourceMetadata.isPortrait && rawW > rawH) {
            rawH to rawW
        } else if (!request.sourceMetadata.isPortrait && rawH > rawW) {
            rawH to rawW
        } else {
            rawW to rawH
        }
    }

    private fun startProgressPolling(
        builtTransformer: Transformer,
        sourceDurationMs: Long,
        encoderName: String,
        codecLabel: String,
        callbacks: Callbacks
    ) {
        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                if (isCancelled || transformer !== builtTransformer) return
                val state = builtTransformer.getProgress(progressHolder)
                val elapsedMs = (SystemClock.elapsedRealtime() - startElapsedRealtimeMs).coerceAtLeast(1L)

                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val pct = progressHolder.progress.coerceIn(0, 100)
                    val processedMediaMs = (sourceDurationMs * (pct / 100.0)).toLong()
                    val speed = if (elapsedMs > 400L && processedMediaMs > 0L) {
                        (processedMediaMs.toFloat() / elapsedMs.toFloat()).coerceAtLeast(0.0f)
                    } else 0f
                    val remainingMs = if (pct in 2..99) {
                        val totalEstMs = elapsedMs * (100.0 / pct.toDouble())
                        (totalEstMs - elapsedMs).toLong().coerceAtLeast(0L)
                    } else null

                    callbacks.onProgress(
                        ConversionProgressState(
                            percent = pct,
                            elapsedMs = elapsedMs,
                            estimatedRemainingMs = remainingMs,
                            speedMultiplier = speed,
                            encoderComponentName = encoderName,
                            codecLabel = codecLabel,
                            stageText = "Encoding frames on GPU Surface…"
                        )
                    )
                }
                mainHandler.postDelayed(this, 100L)
            }
        }
        pollingRunnable = runnable
        mainHandler.postDelayed(runnable, 100L)
    }

    private fun stopPolling() {
        pollingRunnable?.let { mainHandler.removeCallbacks(it) }
        pollingRunnable = null
    }

    private fun stopInternal() {
        stopPolling()
        try {
            transformer?.cancel()
        } catch (_: Exception) {
        }
        transformer = null
        deleteTempFile()
    }

    private fun deleteTempFile() {
        try {
            activeTempFile?.let { file ->
                if (file.exists()) file.delete()
            }
        } catch (_: Exception) {
        }
        activeTempFile = null
    }

    private fun buildFriendlyErrorMessage(
        request: ConversionRequest,
        encoderName: String,
        exception: ExportException
    ): String {
        val codeName = exception.errorCodeName
        val detail = exception.localizedMessage?.takeIf { it.isNotBlank() } ?: exception.cause?.localizedMessage
        val base = when {
            codeName.contains("ENCODER_INIT", ignoreCase = true) ||
                codeName.contains("ENCODING_FORMAT_UNSUPPORTED", ignoreCase = true) ->
                "Hardware encoder $encoderName rejected ${request.targetDimensions.width}×${request.targetDimensions.height} " +
                    "at ${request.targetFps} fps and ${FormatUtils.formatBitrate(request.targetVideoBitrateBps.toLong())}."
            codeName.contains("DECODER_INIT", ignoreCase = true) ||
                codeName.contains("DECODING_FORMAT_UNSUPPORTED", ignoreCase = true) ->
                "No compatible hardware decoder could decode the source video (${request.sourceMetadata.videoCodecLabel})."
            codeName.contains("MUX", ignoreCase = true) ->
                "MP4 muxing failed while writing the output container."
            else ->
                "Media3 Transformer stopped with $codeName."
        }
        val strictNote = "\n\nSoftware fallback is disabled to guarantee zero-copy hardware encoding."
        return if (!detail.isNullOrBlank()) "$base\n\nDetails: $detail$strictNote" else "$base$strictNote"
    }
}
