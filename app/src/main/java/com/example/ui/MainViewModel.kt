package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BitrateModeOption
import com.example.data.ConversionRequest
import com.example.data.FormatUtils
import com.example.data.HardwareCodecInfo
import com.example.data.HardwareCodecRepository
import com.example.data.HdrHandlingOption
import com.example.data.ResolutionPreset
import com.example.data.VideoCodecFamily
import com.example.data.VideoMetadata
import com.example.data.VideoMetadataInspector
import com.example.engine.ConversionService
import com.example.engine.ServiceConversionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val codecRepository = HardwareCodecRepository()
    private val metadataInspector = VideoMetadataInspector(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var conversionService: ConversionService? = null
    private var isServiceBound = false
    private var serviceStateJob: Job? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? ConversionService.LocalBinder ?: return
            val boundService = binder.getService()
            conversionService = boundService
            isServiceBound = true
            observeServiceState(boundService)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serviceStateJob?.cancel()
            serviceStateJob = null
            conversionService = null
            isServiceBound = false
        }
    }

    init {
        bindConversionService()
        scanHardwareCodecs()
    }

    private fun bindConversionService() {
        val context = getApplication<Application>()
        val intent = Intent(context, ConversionService::class.java)
        try {
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (_: Exception) {
        }
    }

    private fun observeServiceState(service: ConversionService) {
        serviceStateJob?.cancel()
        serviceStateJob = viewModelScope.launch {
            service.state.collect { state ->
                when (state) {
                    is ServiceConversionState.Idle -> Unit
                    is ServiceConversionState.Running -> {
                        _uiState.update {
                            it.copy(
                                screen = AppScreen.Converting,
                                progress = state.progress
                            )
                        }
                    }
                    is ServiceConversionState.Completed -> {
                        _uiState.update {
                            it.copy(
                                screen = AppScreen.Result,
                                result = state.result
                            )
                        }
                    }
                    is ServiceConversionState.Error -> {
                        _uiState.update { current ->
                            current.copy(
                                screen = if (current.config != null) AppScreen.Config else AppScreen.Home,
                                errorDialog = ErrorDialogState(state.title, state.message)
                            )
                        }
                        service.resetStateToIdle()
                    }
                    is ServiceConversionState.Cancelled -> {
                        _uiState.update { current ->
                            current.copy(
                                screen = if (current.config != null) AppScreen.Config else AppScreen.Home
                            )
                        }
                        service.resetStateToIdle()
                    }
                }
            }
        }
    }

    fun scanHardwareCodecs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningCodecs = true) }
            val codecs = codecRepository.discoverHardwareEncoders()
            _uiState.update { state ->
                val updatedConfig = state.config?.let { cfg ->
                    val stillValid = codecs.find { it.componentName == cfg.selectedCodec.componentName }
                    val chosen = stillValid ?: defaultCodec(codecs)
                    if (chosen != null) rebuildConfigWithCodec(cfg, chosen) else cfg
                }
                state.copy(
                    isScanningCodecs = false,
                    availableCodecs = codecs,
                    config = updatedConfig
                )
            }
        }
    }

    fun onVideoSelected(uri: Uri) {
        val currentCodecs = _uiState.value.availableCodecs
        if (currentCodecs.isEmpty() && !_uiState.value.isScanningCodecs) {
            _uiState.update {
                it.copy(
                    errorDialog = ErrorDialogState(
                        title = "No Hardware Encoders Found",
                        message = "This device does not expose any hardware-accelerated MP4 video encoders. Software fallback is strictly disabled."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isInspectingVideo = true) }
            try {
                val metadata = metadataInspector.inspect(uri)
                val codecs = if (_uiState.value.availableCodecs.isEmpty()) {
                    codecRepository.discoverHardwareEncoders()
                } else {
                    _uiState.value.availableCodecs
                }
                val initialCodec = defaultCodec(codecs)
                if (initialCodec == null) {
                    _uiState.update {
                        it.copy(
                            isInspectingVideo = false,
                            errorDialog = ErrorDialogState(
                                title = "No Hardware Encoders Found",
                                message = "No hardware-accelerated MP4 video encoder is available on this device."
                            )
                        )
                    }
                    return@launch
                }

                val initialConfig = createInitialConfig(metadata, initialCodec)
                conversionService?.resetStateToIdle()
                _uiState.update {
                    it.copy(
                        isInspectingVideo = false,
                        availableCodecs = codecs,
                        config = initialConfig,
                        result = null,
                        screen = AppScreen.Config
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isInspectingVideo = false,
                        errorDialog = ErrorDialogState(
                            title = "Cannot Read Video",
                            message = e.localizedMessage
                                ?: "Unable to inspect the selected file. Make sure it is a valid video."
                        )
                    )
                }
            }
        }
    }

    fun selectCodec(codec: HardwareCodecInfo) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            state.copy(config = rebuildConfigWithCodec(current, codec))
        }
    }

    fun selectResolution(preset: ResolutionPreset) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            if (preset.shortSidePx != null && preset.shortSidePx > current.metadata.shortSidePx) {
                return@update state
            }
            val dims = FormatUtils.computeAlignedDimensions(
                displayWidth = current.metadata.displayWidth,
                displayHeight = current.metadata.displayHeight,
                preset = preset,
                widthAlignment = current.selectedCodec.widthAlignment,
                heightAlignment = current.selectedCodec.heightAlignment
            )
            state.copy(
                config = current.copy(
                    selectedResolution = preset,
                    alignedDimensions = dims
                )
            )
        }
    }

    fun setTargetFps(fps: Int) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            val clamped = fps.coerceIn(1, current.metadata.fpsRounded.coerceAtLeast(1))
            state.copy(config = current.copy(targetFps = clamped))
        }
    }

    fun setTargetBitrateBps(bitrateBps: Int) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            val minBps = current.minSelectableBitrateBps.toInt()
            val maxBps = current.selectedCodec.maxBitrateBps.coerceAtLeast(minBps)
            val clamped = bitrateBps.coerceIn(minBps, maxBps)
            state.copy(config = current.copy(targetVideoBitrateBps = clamped))
        }
    }

    fun setBitratePercentOfOriginal(percent: Float) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            val target = (current.metadata.videoBitrateBps * percent).toLong()
                .coerceIn(current.minSelectableBitrateBps, current.selectedCodec.maxBitrateBps.toLong())
                .toInt()
            state.copy(config = current.copy(targetVideoBitrateBps = target))
        }
    }

    fun setBitrateMode(mode: BitrateModeOption) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            if (mode == BitrateModeOption.CBR && !current.selectedCodec.supportsCbr) {
                return@update state
            }
            state.copy(config = current.copy(bitrateMode = mode))
        }
    }

    fun setRemoveAudio(remove: Boolean) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            state.copy(config = current.copy(removeAudio = remove))
        }
    }

    fun setHdrHandling(option: HdrHandlingOption) {
        _uiState.update { state ->
            val current = state.config ?: return@update state
            if (option == HdrHandlingOption.KEEP_HDR && !current.selectedCodec.supports10BitHdr) {
                return@update state
            }
            state.copy(config = current.copy(hdrHandling = option))
        }
    }

    fun startConversion() {
        val currentConfig = _uiState.value.config ?: return
        val service = conversionService
        if (service == null) {
            _uiState.update {
                it.copy(
                    errorDialog = ErrorDialogState(
                        title = "Service Unavailable",
                        message = "Conversion background service is still initializing. Please tap Convert again."
                    )
                )
            }
            bindConversionService()
            return
        }

        // Start foreground service explicitly so HyperOS keeps it alive if user leaves the app
        val context = getApplication<Application>()
        try {
            context.startForegroundService(Intent(context, ConversionService::class.java))
        } catch (_: Exception) {
            try {
                context.startService(Intent(context, ConversionService::class.java))
            } catch (_: Exception) {
            }
        }

        val request = ConversionRequest(
            sourceUri = currentConfig.metadata.uri,
            sourceMetadata = currentConfig.metadata,
            targetCodec = currentConfig.selectedCodec,
            targetResolution = currentConfig.selectedResolution,
            targetDimensions = currentConfig.alignedDimensions,
            targetFps = currentConfig.targetFps,
            targetVideoBitrateBps = currentConfig.targetVideoBitrateBps,
            bitrateMode = currentConfig.bitrateMode,
            removeAudio = if (!currentConfig.metadata.hasAudio) true else currentConfig.removeAudio,
            hdrHandling = currentConfig.effectiveHdrHandling
        )

        service.startConversion(request)
    }

    fun cancelConversion() {
        conversionService?.cancelConversion()
    }

    fun backToHome() {
        if (_uiState.value.screen == AppScreen.Converting) return
        conversionService?.resetStateToIdle()
        _uiState.update {
            it.copy(
                screen = AppScreen.Home,
                result = null
            )
        }
    }

    fun backToConfig() {
        if (_uiState.value.screen == AppScreen.Converting) return
        conversionService?.resetStateToIdle()
        _uiState.update { state ->
            state.copy(
                screen = if (state.config != null) AppScreen.Config else AppScreen.Home
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorDialog = null) }
    }

    override fun onCleared() {
        serviceStateJob?.cancel()
        if (isServiceBound) {
            try {
                getApplication<Application>().unbindService(serviceConnection)
            } catch (_: Exception) {
            }
            isServiceBound = false
        }
        super.onCleared()
    }

    private fun defaultCodec(codecs: List<HardwareCodecInfo>): HardwareCodecInfo? {
        return codecs.firstOrNull { it.codecFamily == VideoCodecFamily.HEVC }
            ?: codecs.firstOrNull { it.codecFamily == VideoCodecFamily.AVC }
            ?: codecs.firstOrNull()
    }

    private fun createInitialConfig(
        metadata: VideoMetadata,
        codec: HardwareCodecInfo
    ): ConversionConfig {
        val defaultDims = FormatUtils.computeAlignedDimensions(
            displayWidth = metadata.displayWidth,
            displayHeight = metadata.displayHeight,
            preset = ResolutionPreset.ORIGINAL,
            widthAlignment = codec.widthAlignment,
            heightAlignment = codec.heightAlignment
        )
        val initialBitrate = (metadata.videoBitrateBps * 0.65).toLong()
            .coerceIn(
                maxOf(50_000L, codec.minBitrateBps.toLong()),
                codec.maxBitrateBps.toLong().coerceAtLeast(50_000L)
            )
            .toInt()
        val defaultHdr = if (metadata.isHdr && codec.supports10BitHdr) {
            HdrHandlingOption.KEEP_HDR
        } else {
            HdrHandlingOption.TONE_MAP_TO_SDR
        }
        return ConversionConfig(
            metadata = metadata,
            selectedCodec = codec,
            selectedResolution = ResolutionPreset.ORIGINAL,
            alignedDimensions = defaultDims,
            targetFps = metadata.fpsRounded.coerceAtLeast(1),
            targetVideoBitrateBps = initialBitrate,
            bitrateMode = BitrateModeOption.VBR,
            removeAudio = !metadata.hasAudio,
            hdrHandling = defaultHdr
        )
    }

    private fun rebuildConfigWithCodec(
        current: ConversionConfig,
        newCodec: HardwareCodecInfo
    ): ConversionConfig {
        val dims = FormatUtils.computeAlignedDimensions(
            displayWidth = current.metadata.displayWidth,
            displayHeight = current.metadata.displayHeight,
            preset = current.selectedResolution,
            widthAlignment = newCodec.widthAlignment,
            heightAlignment = newCodec.heightAlignment
        )
        val minBps = maxOf(50_000L, newCodec.minBitrateBps.toLong())
        val maxBps = newCodec.maxBitrateBps.toLong().coerceAtLeast(minBps)
        val clampedBitrate = current.targetVideoBitrateBps.toLong().coerceIn(minBps, maxBps).toInt()
        val mode = if (current.bitrateMode == BitrateModeOption.CBR && !newCodec.supportsCbr) {
            BitrateModeOption.VBR
        } else {
            current.bitrateMode
        }
        val hdr = if (current.metadata.isHdr && newCodec.supports10BitHdr) {
            current.hdrHandling
        } else {
            HdrHandlingOption.TONE_MAP_TO_SDR
        }
        return current.copy(
            selectedCodec = newCodec,
            alignedDimensions = dims,
            targetVideoBitrateBps = clampedBitrate,
            bitrateMode = mode,
            hdrHandling = hdr
        )
    }
}
