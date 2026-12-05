package com.livetranslate.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.livetranslate.app.asr.AsrModelFiles
import com.livetranslate.app.asr.ModelDownloadState
import com.livetranslate.app.asr.ModelDownloader
import com.livetranslate.app.asr.SherpaOnnxAsrEngine
import com.livetranslate.app.audio.AudioCaptureBus
import com.livetranslate.app.audio.AudioCaptureService
import com.livetranslate.app.audio.AudioInputPreference
import com.livetranslate.app.audio.AudioInputStatus
import com.livetranslate.app.translate.AppPreferences
import com.livetranslate.app.translate.HybridTranslationEngine
import com.livetranslate.app.translate.TranscriptLine
import com.livetranslate.app.translate.TranscriptStabilizer
import com.livetranslate.app.translate.TranslationMode
import com.livetranslate.app.translate.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

data class MainUiState(
    val asrModelState: ModelDownloadState = ModelDownloadState.NotDownloaded,
    val isMlKitReady: Boolean = false,
    val isDownloadingModels: Boolean = false,
    val modelStatusMessage: String? = null,
    val committedLines: List<TranscriptLine> = emptyList(),
    val liveDraft: TranscriptLine? = null,
    val freezeScroll: Boolean = false,
    val bannerMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = AppPreferences(appContext)
    private val modelDownloader = ModelDownloader(appContext)
    private val translationEngine = HybridTranslationEngine()
    private val stabilizer = TranscriptStabilizer()
    private val nextLineId = AtomicLong(1L)

    val settings: StateFlow<UserSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    val audioStatus: StateFlow<AudioInputStatus> = AudioCaptureBus.audioStatus
    val isCapturing: StateFlow<Boolean> = AudioCaptureBus.isCapturing

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    @Volatile
    private var asrEngine: SherpaOnnxAsrEngine? = null
    private var asrCollectorJob: Job? = null
    private var draftTranslationJob: Job? = null

    init {
        checkExistingModels()
        observeAudioChunks()
    }

    private fun checkExistingModels() {
        viewModelScope.launch(Dispatchers.IO) {
            val readyAsr = modelDownloader.getReadyFilesOrNull()
            val mlKitReady = translationEngine.isOfflineModelReady()

            if (readyAsr != null) {
                initAsrEngine(readyAsr)
                _uiState.update {
                    it.copy(
                        asrModelState = ModelDownloadState.Ready(readyAsr),
                        isMlKitReady = mlKitReady
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        asrModelState = ModelDownloadState.NotDownloaded,
                        isMlKitReady = mlKitReady
                    )
                }
            }
        }
    }

    fun downloadOfflineModels() {
        if (_uiState.value.isDownloadingModels) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingModels = true,
                    modelStatusMessage = "Preparing offline model download...",
                    bannerMessage = null
                )
            }
            try {
                val asrFiles = modelDownloader.downloadIfNeeded { progressState ->
                    _uiState.update { it.copy(asrModelState = progressState) }
                }
                initAsrEngine(asrFiles)

                _uiState.update {
                    it.copy(modelStatusMessage = "Downloading ML Kit Tamil model (~30 MB)...")
                }
                withContext(Dispatchers.IO) {
                    translationEngine.ensureOfflineModelReady()
                }
                _uiState.update {
                    it.copy(
                        asrModelState = ModelDownloadState.Ready(asrFiles),
                        isMlKitReady = true,
                        isDownloadingModels = false,
                        modelStatusMessage = null,
                        bannerMessage = "Offline English + Tamil models are ready."
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isDownloadingModels = false,
                        modelStatusMessage = null,
                        asrModelState = ModelDownloadState.Error(t.message ?: "Download failed"),
                        bannerMessage = "Model download failed: ${t.message}"
                    )
                }
            }
        }
    }

    private suspend fun initAsrEngine(files: AsrModelFiles) {
        withContext(Dispatchers.IO) {
            if (asrEngine == null) {
                asrEngine = SherpaOnnxAsrEngine(files)
            }
        }
    }

    private fun observeAudioChunks() {
        asrCollectorJob?.cancel()
        asrCollectorJob = viewModelScope.launch(Dispatchers.Default) {
            AudioCaptureBus.pcmFloatChunks.collect { chunk ->
                val engine = asrEngine ?: return@collect
                val step = engine.acceptAudio(chunk)
                if (step.text.isBlank() && !step.isEndpoint) return@collect

                val decision = stabilizer.onAsrUpdate(
                    recognizedText = step.text,
                    isEndpoint = step.isEndpoint,
                    nowMs = System.currentTimeMillis()
                )

                val committed = decision.commitEnglish
                if (!committed.isNullOrBlank()) {
                    val lineId = nextLineId.getAndIncrement()
                    val placeholder = TranscriptLine(
                        id = lineId,
                        englishText = committed,
                        tamilText = "…",
                        isFinal = true,
                        providerTag = "..."
                    )
                    _uiState.update { state ->
                        state.copy(
                            committedLines = (state.committedLines + placeholder).takeLast(120),
                            liveDraft = null
                        )
                    }
                    translateCommittedLine(lineId, committed)
                } else if (decision.liveDraftEnglish.isNotBlank()) {
                    val existingDraft = _uiState.value.liveDraft
                    val draftTamil = existingDraft?.tamilText ?: ""
                    _uiState.update {
                        it.copy(
                            liveDraft = TranscriptLine(
                                id = -1L,
                                englishText = decision.liveDraftEnglish,
                                tamilText = draftTamil,
                                isFinal = false,
                                providerTag = "Live"
                            )
                        )
                    }
                    if (decision.shouldTranslateDraft) {
                        translateLiveDraft(decision.liveDraftEnglish)
                    }
                }
            }
        }
    }

    private fun translateLiveDraft(englishDraft: String) {
        if (draftTranslationJob?.isActive == true) return
        draftTranslationJob = viewModelScope.launch(Dispatchers.IO) {
            val result = translationEngine.translateDraft(englishDraft)
            _uiState.update { state ->
                val currentDraft = state.liveDraft ?: return@update state
                state.copy(
                    liveDraft = currentDraft.copy(
                        tamilText = result.tamilText.ifBlank { currentDraft.tamilText },
                        providerTag = result.providerTag
                    )
                )
            }
        }
    }

    private fun translateCommittedLine(lineId: Long, englishText: String) {
        val prevContext = _uiState.value.committedLines
            .dropLast(1)
            .takeLast(2)
            .joinToString(" ") { it.englishText }

        viewModelScope.launch(Dispatchers.IO) {
            val result = translationEngine.translateFinal(
                englishText = englishText,
                settings = settings.value,
                previousContext = prevContext
            )
            _uiState.update { state ->
                val updated = state.committedLines.map { line ->
                    if (line.id == lineId) {
                        line.copy(
                            tamilText = result.tamilText,
                            providerTag = result.providerTag
                        )
                    } else {
                        line
                    }
                }
                state.copy(
                    committedLines = updated,
                    bannerMessage = if (result.fellBackToOffline && result.warning != null) {
                        "Online fallback (${result.warning}) -> using ML Kit"
                    } else {
                        state.bannerMessage
                    }
                )
            }
        }
    }

    fun startListening() {
        val currentAsr = _uiState.value.asrModelState
        if (currentAsr !is ModelDownloadState.Ready) {
            _uiState.update {
                it.copy(bannerMessage = "Please download the offline English ASR model first.")
            }
            return
        }
        _uiState.update { it.copy(bannerMessage = null) }
        AudioCaptureService.start(appContext, settings.value.audioInputPreference)
    }

    fun stopListening() {
        AudioCaptureService.stop(appContext)
        asrEngine?.resetStream()
        stabilizer.reset()
        _uiState.update { it.copy(liveDraft = null) }
    }

    fun clearTranscript() {
        stabilizer.reset()
        asrEngine?.resetStream()
        _uiState.update {
            it.copy(committedLines = emptyList(), liveDraft = null, bannerMessage = null)
        }
    }

    fun toggleFreezeScroll() {
        _uiState.update { it.copy(freezeScroll = !it.freezeScroll) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun cycleTranslationMode() {
        viewModelScope.launch {
            val next = when (settings.value.translationMode) {
                TranslationMode.OFFLINE_ONLY -> TranslationMode.HYBRID_GEMINI
                TranslationMode.HYBRID_GEMINI -> TranslationMode.ONLINE_ONLY
                TranslationMode.ONLINE_ONLY -> TranslationMode.OFFLINE_ONLY
            }
            preferences.updateTranslationMode(next)
        }
    }

    fun updateTranslationMode(mode: TranslationMode) {
        viewModelScope.launch { preferences.updateTranslationMode(mode) }
    }

    fun updateGeminiConfig(apiKey: String, model: String) {
        viewModelScope.launch { preferences.updateGeminiConfig(apiKey, model) }
    }

    fun updateAudioPreference(pref: AudioInputPreference) {
        viewModelScope.launch {
            preferences.updateAudioInputPreference(pref)
            if (isCapturing.value) {
                AudioCaptureService.updatePreference(appContext, pref)
            }
        }
    }

    fun updateTamilFontSize(sizeSp: Float) {
        viewModelScope.launch { preferences.updateTamilFontSize(sizeSp) }
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferences.updateKeepScreenOn(enabled) }
    }

    override fun onCleared() {
        asrCollectorJob?.cancel()
        asrEngine?.release()
        translationEngine.close()
        super.onCleared()
    }
}
