package com.example

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.components.HardwareErrorDialog
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.theme.SnapConvertTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            SnapConvertTheme(darkTheme = false, dynamicColor = false) {
                val context = LocalContext.current
                val view = LocalView.current
                val viewModel: MainViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                val useDarkStatusBarIcons = uiState.screen is AppScreen.Config
                val useDarkNavBarIcons = uiState.screen !is AppScreen.Home
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = useDarkStatusBarIcons
                    controller.isAppearanceLightNavigationBars = useDarkNavBarIcons
                }

                // Zero-permission Android Photo Picker (VideoOnly)
                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri: Uri? ->
                    if (uri != null) {
                        viewModel.onVideoSelected(uri)
                    }
                }

                // Secondary SAF picker for raw files in Downloads / Folders
                val openDocumentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: Exception) {
                        }
                        viewModel.onVideoSelected(uri)
                    }
                }

                // Graceful Android 13+ notification permission request before starting conversion
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    // Proceed with conversion regardless so denied notification permission never blocks encoding
                    viewModel.startConversion()
                }

                val launchGalleryPicker = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                }

                val launchRawPicker = {
                    openDocumentLauncher.launch(arrayOf("video/*"))
                }

                val triggerConversion = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.startConversion()
                    }
                }

                // Handle Back navigation for non-Home screens
                BackHandler(enabled = uiState.screen is AppScreen.Config) {
                    viewModel.backToHome()
                }
                BackHandler(enabled = uiState.screen is AppScreen.Result) {
                    viewModel.backToHome()
                }

                Surface(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = uiState.screen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            is AppScreen.Home -> {
                                HomeScreen(
                                    isScanningCodecs = uiState.isScanningCodecs,
                                    availableCodecs = uiState.availableCodecs,
                                    isInspectingVideo = uiState.isInspectingVideo,
                                    onPickFromGallery = launchGalleryPicker,
                                    onBrowseRawFiles = launchRawPicker
                                )
                            }
                            is AppScreen.Config -> {
                                val config = uiState.config
                                if (config != null) {
                                    ConfigScreen(
                                        config = config,
                                        availableCodecs = uiState.availableCodecs,
                                        onBack = viewModel::backToHome,
                                        onChangeVideo = launchGalleryPicker,
                                        onBrowseRawFiles = launchRawPicker,
                                        onSelectCodec = viewModel::selectCodec,
                                        onSelectResolution = viewModel::selectResolution,
                                        onTargetFpsChange = viewModel::setTargetFps,
                                        onTargetBitrateChange = viewModel::setTargetBitrateBps,
                                        onBitratePercentSelected = viewModel::setBitratePercentOfOriginal,
                                        onBitrateModeChange = viewModel::setBitrateMode,
                                        onRemoveAudioChange = viewModel::setRemoveAudio,
                                        onHdrHandlingChange = viewModel::setHdrHandling,
                                        onStartConversion = triggerConversion
                                    )
                                }
                            }
                            is AppScreen.Converting -> {
                                ProgressScreen(
                                    progress = uiState.progress,
                                    onCancel = viewModel::cancelConversion
                                )
                            }
                            is AppScreen.Result -> {
                                val result = uiState.result
                                if (result != null) {
                                    ResultScreen(
                                        result = result,
                                        onPlayVideo = {
                                            val playIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(result.outputUri, "video/mp4")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            try {
                                                context.startActivity(playIntent)
                                            } catch (_: Exception) {
                                                Toast.makeText(
                                                    context,
                                                    getString(R.string.result_no_player),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        onShareVideo = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, result.outputUri)
                                                clipData = ClipData.newRawUri(null, result.outputUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, getString(R.string.result_share))
                                            )
                                        },
                                        onConvertAnother = viewModel::backToHome
                                    )
                                }
                            }
                        }
                    }

                    uiState.errorDialog?.let { error ->
                        HardwareErrorDialog(
                            error = error,
                            onDismiss = viewModel::dismissError
                        )
                    }
                }
            }
        }
    }
}
