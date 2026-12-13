package com.livetranslate.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.livetranslate.app.ui.BibleVerseSheet
import com.livetranslate.app.ui.CompanionBuddyScreen
import com.livetranslate.app.ui.MainViewModel
import com.livetranslate.app.ui.SettingsSheet
import com.livetranslate.app.ui.theme.LiveTranslateTheme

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

            val songJsonPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    val jsonText = runCatching {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                    if (!jsonText.isNullOrBlank()) {
                        viewModel.importSongsFromJson(jsonText)
                    }
                }
            }

            LiveTranslateTheme(
                themeMode = settings.themeMode,
                accentOption = settings.accentColor
            ) {
                CompanionBuddyScreen(
                    uiState = uiState,
                    settings = settings,
                    audioStatus = audioStatus,
                    isCapturing = isCapturing,
                    onSelectTab = viewModel::selectTab,
                    onSelectTargetLanguage = viewModel::updateTargetLanguage,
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
                    onDismissBanner = viewModel::dismissBanner,
                    onBibleReferenceClick = viewModel::openBibleReference,
                    onSongSearchChange = viewModel::updateSongSearch,
                    onSaveSong = viewModel::saveSong,
                    onDeleteSong = viewModel::deleteSong,
                    onImportSongsClick = {
                        songJsonPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onSyncSongsUrl = viewModel::syncSongsFromUrl
                )

                BibleVerseSheet(
                    state = uiState.bibleSheetState,
                    isDownloadingPack = uiState.isDownloadingBible,
                    fontSizeSp = settings.teleprompterFontSizeSp,
                    onDownloadBiblePack = viewModel::downloadBiblePackForActiveLanguage,
                    onDismiss = viewModel::closeBibleSheet
                )

                if (showSettings) {
                    SettingsSheet(
                        settings = settings,
                        asrModelState = uiState.asrModelState,
                        isMlKitReadyForLang = uiState.isMlKitReadyForLang,
                        isBibleReadyForLang = uiState.isBibleReadyForLang,
                        isEnglishBibleReady = uiState.isEnglishBibleReady,
                        isDownloadingModels = uiState.isDownloadingModels,
                        isDownloadingBible = uiState.isDownloadingBible,
                        onDismiss = { showSettings = false },
                        onUpdateTargetLanguage = viewModel::updateTargetLanguage,
                        onUpdateThemeMode = viewModel::updateThemeMode,
                        onUpdateAccentColor = viewModel::updateAccentColor,
                        onUpdateMode = viewModel::updateTranslationMode,
                        onSaveGeminiConfig = { key, model ->
                            viewModel.updateGeminiConfig(key, model)
                            showSettings = false
                        },
                        onUpdateAudioPref = viewModel::updateAudioPreference,
                        onUpdateFontSize = viewModel::updateFontSize,
                        onUpdateKeepScreenOn = viewModel::updateKeepScreenOn,
                        onDownloadModels = viewModel::downloadOfflineModels,
                        onDownloadBiblePack = viewModel::downloadBiblePackForActiveLanguage,
                        onOpenUrl = { url ->
                            runCatching {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    )
                }
            }
        }
    }
}
