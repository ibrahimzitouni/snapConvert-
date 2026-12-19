package com.example.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ConversionProgressState
import com.example.data.ConversionRequest
import com.example.data.ConversionResult
import com.example.data.FormatUtils
import com.example.data.MediaStoreSaver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ServiceConversionState {
    data object Idle : ServiceConversionState
    data class Running(val progress: ConversionProgressState) : ServiceConversionState
    data class Completed(val result: ConversionResult) : ServiceConversionState
    data class Error(val title: String, val message: String) : ServiceConversionState
    data object Cancelled : ServiceConversionState
}

/**
 * Bound Foreground Service (dataSync) protecting hardware video conversion
 * from being throttled or killed by HyperOS / Android background limits.
 */
class ConversionService : Service() {

    companion object {
        private const val CHANNEL_ID = "snapconvert_encoding_channel"
        private const val NOTIFICATION_ID = 10042
        private const val ACTION_CANCEL = "com.example.action.CANCEL_CONVERSION"
        private const val WAKELOCK_TAG = "SnapConvert:HardwareEncodingWakeLock"
    }

    inner class LocalBinder : Binder() {
        fun getService(): ConversionService = this@ConversionService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var converterEngine: VideoConverterEngine
    private lateinit var mediaStoreSaver: MediaStoreSaver
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeRequest: ConversionRequest? = null
    private var isForegroundActive = false
    private var isSaving = false
    private var lastNotificationUpdateMs = 0L

    private val _state = MutableStateFlow<ServiceConversionState>(ServiceConversionState.Idle)
    val state: StateFlow<ServiceConversionState> = _state.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        converterEngine = VideoConverterEngine(applicationContext)
        mediaStoreSaver = MediaStoreSaver(applicationContext)
        ensureNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelConversion()
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        converterEngine.cancel {
            activeRequest = null
            isSaving = false
            _state.value = ServiceConversionState.Error(
                title = "Background Limit Reached",
                message = "Android stopped the foreground conversion service after reaching the system dataSync time limit."
            )
            finishForegroundAndWakeLock()
        }
    }

    fun startConversion(request: ConversionRequest) {
        activeRequest = request
        isSaving = false
        val initialProgress = ConversionProgressState(
            percent = 0,
            elapsedMs = 0L,
            encoderComponentName = request.targetCodec.componentName,
            codecLabel = request.targetCodec.displayName,
            stageText = getString(R.string.progress_preparing)
        )
        _state.value = ServiceConversionState.Running(initialProgress)

        acquireWakeLock()
        enterForeground(buildNotification(initialProgress))

        converterEngine.start(
            request = request,
            callbacks = object : VideoConverterEngine.Callbacks {
                override fun onProgress(state: ConversionProgressState) {
                    _state.value = ServiceConversionState.Running(state)
                    val now = System.currentTimeMillis()
                    if (now - lastNotificationUpdateMs >= 350L || state.percent == 100) {
                        lastNotificationUpdateMs = now
                        updateNotification(buildNotification(state))
                    }
                }

                override fun onCompleted(
                    outputFile: File,
                    stats: VideoConverterEngine.ExportStats
                ) {
                    isSaving = true
                    val savingState = ConversionProgressState(
                        percent = 100,
                        elapsedMs = stats.elapsedMs,
                        estimatedRemainingMs = 0L,
                        speedMultiplier = stats.avgSpeed,
                        encoderComponentName = stats.encoderName,
                        codecLabel = request.targetCodec.displayName,
                        stageText = getString(R.string.progress_saving),
                        isSaving = true
                    )
                    _state.value = ServiceConversionState.Running(savingState)
                    updateNotification(buildNotification(savingState))

                    serviceScope.launch {
                        try {
                            val outputName = buildOutputFileName(request, stats)
                            val saved = mediaStoreSaver.saveToMovies(outputFile, outputName)
                            val durationSec = request.sourceMetadata.durationSeconds
                            val effectiveOutputBitrate = stats.averageVideoBitrateBps
                                ?: if (durationSec > 0.05) {
                                    ((saved.sizeBytes * 8.0) / durationSec).toLong()
                                } else {
                                    request.targetVideoBitrateBps.toLong()
                                }
                            _state.value = ServiceConversionState.Completed(
                                ConversionResult(
                                    outputUri = saved.uri,
                                    outputFileName = saved.displayName,
                                    sourceMetadata = request.sourceMetadata,
                                    outputSizeBytes = saved.sizeBytes,
                                    outputWidth = stats.outputWidth,
                                    outputHeight = stats.outputHeight,
                                    outputFps = stats.outputFps,
                                    outputBitrateBps = effectiveOutputBitrate,
                                    outputCodecLabel = request.targetCodec.displayName,
                                    encoderComponentName = stats.encoderName,
                                    audioRemoved = request.removeAudio || !request.sourceMetadata.hasAudio,
                                    elapsedMs = stats.elapsedMs,
                                    averageSpeedMultiplier = stats.avgSpeed
                                )
                            )
                        } catch (e: Exception) {
                            mediaStoreSaver.safeDeleteTemp(outputFile)
                            _state.value = ServiceConversionState.Error(
                                title = "Failed to Save Video",
                                message = e.localizedMessage ?: "Unable to write output MP4 into Movies/SnapConvert."
                            )
                        } finally {
                            isSaving = false
                            activeRequest = null
                            finishForegroundAndWakeLock()
                        }
                    }
                }

                override fun onError(title: String, message: String) {
                    isSaving = false
                    activeRequest = null
                    _state.value = ServiceConversionState.Error(title, message)
                    finishForegroundAndWakeLock()
                }

                override fun onCancelled() {
                    isSaving = false
                    activeRequest = null
                    _state.value = ServiceConversionState.Cancelled
                    finishForegroundAndWakeLock()
                }
            }
        )
    }

    fun cancelConversion() {
        if (isSaving) return
        converterEngine.cancel {
            isSaving = false
            activeRequest = null
            _state.value = ServiceConversionState.Cancelled
            finishForegroundAndWakeLock()
        }
    }

    fun resetStateToIdle() {
        if (_state.value !is ServiceConversionState.Running) {
            _state.value = ServiceConversionState.Idle
        }
    }

    override fun onDestroy() {
        converterEngine.release()
        finishForegroundAndWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildOutputFileName(
        request: ConversionRequest,
        stats: VideoConverterEngine.ExportStats
    ): String {
        val base = FormatUtils.sanitizeFileNameBase(request.sourceMetadata.displayName)
        val shortSide = minOf(stats.outputWidth, stats.outputHeight)
        val resTag = "${shortSide}p"
        val fpsTag = "${stats.outputFps}fps"
        val codecTag = when (request.targetCodec.codecFamily) {
            com.example.data.VideoCodecFamily.HEVC -> "hevc"
            com.example.data.VideoCodecFamily.AVC -> "avc"
            com.example.data.VideoCodecFamily.AV1 -> "av1"
            com.example.data.VideoCodecFamily.VP9 -> "vp9"
            else -> "hw"
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "${base}_${codecTag}_${resTag}_${fpsTag}_${stamp}.mp4"
    }

    private fun enterForeground(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundActive = true
        } catch (_: Exception) {
            isForegroundActive = false
        }
    }

    private fun updateNotification(notification: Notification) {
        if (!isForegroundActive) return
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
        }
    }

    private fun finishForegroundAndWakeLock() {
        releaseWakeLock()
        if (isForegroundActive) {
            try {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            } catch (_: Exception) {
            }
            isForegroundActive = false
        }
        stopSelf()
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.let {
                if (!it.isHeld) {
                    it.acquire(60L * 60L * 1000L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(progress: ConversionProgressState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, ConversionService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPendingIntent = PendingIntent.getService(
            this,
            1,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = when {
            progress.isSaving -> getString(R.string.notif_saving)
            progress.speedMultiplier > 0.05f -> getString(
                R.string.notif_progress_format,
                progress.percent,
                getString(R.string.progress_speed_format, progress.speedMultiplier)
            )
            else -> getString(R.string.notif_preparing)
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(contentText)
            .setSubText(progress.encoderComponentName.ifBlank { progress.codecLabel })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPendingIntent)
            .setProgress(100, progress.percent, progress.isSaving || progress.percent == 0)

        if (!progress.isSaving) {
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.notif_cancel),
                cancelPendingIntent
            )
        }

        return builder.build()
    }
}
