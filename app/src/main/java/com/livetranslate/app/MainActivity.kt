package com.livetranslate.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.livetranslate.app.ui.MainViewModel
import com.livetranslate.app.ui.SettingsSheet
import com.livetranslate.app.ui.TeleprompterScreen

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val settings by viewModel.settings.collectAsState()
            val audioStatus by viewModel.audioStatus.collectAsState()
            val isCapturing by viewModel.isCapturing.collectAsState()
            var showSettings by remember { mutableStateOf(false) }

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                if (micGranted) {
                    viewModel.startListening()
                }
            }

            MaterialTheme(colorScheme = darkColorScheme()) {
                TeleprompterScreen(
                    uiState = uiState,
                    settings = settings,
                    audioStatus = audioStatus,
                    isCapturing = isCapturing,
                    onToggleCapture = {
                        if (isCapturing) {
                            viewModel.stopListening()
                        } else {
                            val needed = buildList {
                                if (ContextCompat.checkSelfPermission(
                                        this@MainActivity,
                                        Manifest.permission.RECORD_AUDIO
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    add(Manifest.permission.RECORD_AUDIO)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        this@MainActivity,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            if (needed.isEmpty()) {
                                viewModel.startListening()
                            } else {
                                permissionLauncher.launch(needed.toTypedArray())
                            }
                        }
                    },
                    onToggleFreeze = viewModel::toggleFreezeScroll,
                    onClear = viewModel::clearTranscript,
                    onCycleMode = viewModel::cycleTranslationMode,
                    onDownloadModels = viewModel::downloadOfflineModels,
                    onOpenSettings = { showSettings = true },
                    onDismissBanner = viewModel::dismissBanner
                )

                if (showSettings) {
                    SettingsSheet(
                        settings = settings,
                        asrModelState = uiState.asrModelState,
                        isMlKitReady = uiState.isMlKitReady,
                        isDownloadingModels = uiState.isDownloadingModels,
                        onDismiss = { showSettings = false },
                        onUpdateMode = viewModel::updateTranslationMode,
                        onSaveGeminiConfig = { key, model ->
                            viewModel.updateGeminiConfig(key, model)
                            showSettings = false
                        },
                        onUpdateAudioPref = viewModel::updateAudioPreference,
                        onUpdateFontSize = viewModel::updateTamilFontSize,
                        onUpdateKeepScreenOn = viewModel::updateKeepScreenOn,
                        onDownloadModels = viewModel::downloadOfflineModels
                    )
                }
            }
        }
    }
}
