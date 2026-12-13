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
import com.livetranslate.app.bible.BibleReference
import com.livetranslate.app.bible.BibleRepository
import com.livetranslate.app.songs.SongEntry
import com.livetranslate.app.songs.SongsRepository
import com.livetranslate.app.translate.AppPreferences
import com.livetranslate.app.translate.HybridTranslationEngine
import com.livetranslate.app.translate.TargetLanguage
import com.livetranslate.app.translate.TranscriptLine
import com.livetranslate.app.translate.TranscriptStabilizer
import com.livetranslate.app.translate.TranslationMode
import com.livetranslate.app.translate.UserSettings
import com.livetranslate.app.ui.theme.AccentColorOption
import com.livetranslate.app.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

enum class AppTab(val label: String) {
    SONGS("Songs"),
    TRANSCRIPT("Transcript"),
    LIVE_TRANSLATE("Live Translate")
}

data class MainUiState(
    val selectedTab: AppTab = AppTab.LIVE_TRANSLATE,
    val asrModelState: ModelDownloadState = ModelDownloadState.NotDownloaded,
    val isMlKitReadyForLang: Boolean = false,
    val isBibleReadyForLang: Boolean = false,
    val isEnglishBibleReady: Boolean = false,
    val isDownloadingModels: Boolean = false,
    val isDownloadingBible: Boolean = false,
    val modelStatusMessage: String? = null,
    val committedLines: List<TranscriptLine> = emptyList(),
    val liveDraft: TranscriptLine? = null,
    val freezeScroll: Boolean = false,
    val bannerMessage: String? = null,
    val bibleSheetState: BibleSheetState = BibleSheetState.Hidden,
    val songSearchQuery: String = "",
    val songs: List<SongEntry> = emptyList(),
    val isSyncingSongs: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = AppPreferences(appContext)
    private val modelDownloader = ModelDownloader(appContext)
    private val translationEngine = HybridTranslationEngine()
    private val bibleRepository = BibleRepository(appContext, translationEngine)
    private val songsRepository = SongsRepository(appContext)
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
        initializeAppState()
        observeAudioChunks()
    }

    private fun initializeAppState() {
        viewModelScope.launch(Dispatchers.IO) {
            songsRepository.ensureSeeded()
            val songs = songsRepository.search("")
            val readyAsr = modelDownloader.getReadyFilesOrNull()
            val lang = settings.value.targetLanguage
            val mlKitReady = translationEngine.isOfflineModelReady(lang)
            val bibleReady = bibleRepository.isLanguageInstalled(lang)
            val enBibleReady = bibleRepository.isEnglishInstalled()

            if (readyAsr != null) {
                initAsrEngine(readyAsr)
            }

            _uiState.update {
                it.copy(
                    asrModelState = if (readyAsr != null) {
                        ModelDownloadState.Ready(readyAsr)
                    } else {
                        ModelDownloadState.NotDownloaded
                    },
                    isMlKitReadyForLang = mlKitReady,
                    isBibleReadyForLang = bibleReady,
                    isEnglishBibleReady = enBibleReady,
                    songs = songs
                )
            }
        }
    }

    private fun refreshPackStatusesFor(language: TargetLanguage) {
        viewModelScope.launch(Dispatchers.IO) {
            val mlKitReady = translationEngine.isOfflineModelReady(language)
            val bibleReady = bibleRepository.isLanguageInstalled(language)
            val enBibleReady = bibleRepository.isEnglishInstalled()
            _uiState.update {
                it.copy(
                    isMlKitReadyForLang = mlKitReady,
                    isBibleReadyForLang = bibleReady,
                    isEnglishBibleReady = enBibleReady
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab == AppTab.SONGS && isCapturing.value) {
            // Auto-pause live microphone/USB-C listening when switching to Songs tab
            stopListening()
        }
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun downloadOfflineModels() {
        if (_uiState.value.isDownloadingModels) return
        val lang = settings.value.targetLanguage
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingModels = true,
                    modelStatusMessage = "Preparing offline download...",
                    bannerMessage = null
                )
            }
            try {
                val asrFiles = modelDownloader.downloadIfNeeded { progressState ->
                    _uiState.update { it.copy(asrModelState = progressState) }
                }
                initAsrEngine(asrFiles)

                if (lang.supportsOfflineMlKit) {
                    _uiState.update {
                        it.copy(modelStatusMessage = "Downloading ML Kit ${lang.englishName} model (~30 MB)...")
                    }
                    withContext(Dispatchers.IO) {
                        translationEngine.ensureOfflineModelReady(lang)
                    }
                }
                _uiState.update {
                    it.copy(
                        asrModelState = ModelDownloadState.Ready(asrFiles),
                        isMlKitReadyForLang = lang.supportsOfflineMlKit,
                        isDownloadingModels = false,
                        modelStatusMessage = null,
                        bannerMessage = if (lang.supportsOfflineMlKit) {
                            "Offline English ASR + ${lang.englishName} translator are ready."
                        } else {
                            "Offline English ASR is ready. (${lang.englishName} uses Gemini online for live translate.)"
                        }
                    )
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isDownloadingModels = false,
                        modelStatusMessage = null,
                        asrModelState = if (modelDownloader.getReadyFilesOrNull() != null) {
                            ModelDownloadState.Ready(modelDownloader.getReadyFilesOrNull()!!)
                        } else {
                            ModelDownloadState.Error(t.message ?: "Download failed")
                        },
                        bannerMessage = "Model download failed: ${t.message}"
                    )
                }
            }
        }
    }

    fun downloadBiblePackForActiveLanguage() {
        if (_uiState.value.isDownloadingBible) return
        val lang = settings.value.targetLanguage
        viewModelScope.launch {
            _uiState.update {
                it.copy(isDownloadingBible = true, bannerMessage = "Downloading ${lang.englishName} Bible pack...")
            }
            try {
                if (!bibleRepository.isEnglishInstalled()) {
                    bibleRepository.downloadLanguagePack(
                        langCode = BibleRepository.EN_CODE,
                        jsonFilename = BibleRepository.EN_JSON_FILE
                    ) { status ->
                        _uiState.update { it.copy(bannerMessage = status) }
                    }
                }
                bibleRepository.downloadLanguagePack(
                    langCode = lang.code,
                    jsonFilename = lang.bibleJsonFile
                ) { status ->
                    _uiState.update { it.copy(bannerMessage = status) }
                }
                _uiState.update {
                    it.copy(
                        isDownloadingBible = false,
                        isBibleReadyForLang = true,
                        isEnglishBibleReady = true,
                        bannerMessage = "${lang.englishName} & English offline Bibles installed."
                    )
                }
                // Refresh currently open Bible sheet if visible
                val currentSheet = _uiState.value.bibleSheetState
                val openRef = when (currentSheet) {
                    is BibleSheetState.Loaded -> currentSheet.result.reference
                    is BibleSheetState.Error -> currentSheet.reference
                    else -> null
                }
                if (openRef != null) {
                    openBibleReference(openRef)
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isDownloadingBible = false,
                        bannerMessage = "Bible download failed: ${t.message}"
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

                val currentTab = _uiState.value.selectedTab
                val shouldTranslate = currentTab == AppTab.LIVE_TRANSLATE
                val lang = settings.value.targetLanguage

                val committed = decision.commitEnglish
                if (!committed.isNullOrBlank()) {
                    val lineId = nextLineId.getAndIncrement()
                    val placeholder = TranscriptLine(
                        id = lineId,
                        englishText = committed,
                        translatedText = if (shouldTranslate) "…" else "",
                        isFinal = true,
                        providerTag = if (shouldTranslate) "..." else "EN",
                        targetLanguage = lang
                    )
                    _uiState.update { state ->
                        state.copy(
                            committedLines = (state.committedLines + placeholder).takeLast(120),
                            liveDraft = null
                        )
                    }
                    if (shouldTranslate) {
                        translateCommittedLine(lineId, committed)
                    }
                } else if (decision.liveDraftEnglish.isNotBlank()) {
                    val existingDraft = _uiState.value.liveDraft
                    val draftTranslated = if (shouldTranslate) existingDraft?.translatedText.orEmpty() else ""
                    _uiState.update {
                        it.copy(
                            liveDraft = TranscriptLine(
                                id = -1L,
                                englishText = decision.liveDraftEnglish,
                                translatedText = draftTranslated,
                                isFinal = false,
                                providerTag = if (shouldTranslate) "Live" else "EN",
                                targetLanguage = lang
                            )
                        )
                    }
                    if (shouldTranslate && decision.shouldTranslateDraft) {
                        translateLiveDraft(decision.liveDraftEnglish, lang)
                    }
                }
            }
        }
    }

    private fun translateLiveDraft(englishDraft: String, language: TargetLanguage) {
        if (draftTranslationJob?.isActive == true) return
        draftTranslationJob = viewModelScope.launch(Dispatchers.IO) {
            val result = translationEngine.translateDraft(englishDraft, language)
            _uiState.update { state ->
                val currentDraft = state.liveDraft ?: return@update state
                state.copy(
                    liveDraft = currentDraft.copy(
                        translatedText = result.translatedText.ifBlank { currentDraft.translatedText },
                        providerTag = result.providerTag,
                        targetLanguage = language
                    )
                )
            }
        }
    }

    private fun translateCommittedLine(lineId: Long, englishText: String) {
        val currentSettings = settings.value
        val prevContext = _uiState.value.committedLines
            .dropLast(1)
            .takeLast(2)
            .joinToString(" ") { it.englishText }

        viewModelScope.launch(Dispatchers.IO) {
            val result = translationEngine.translateFinal(
                englishText = englishText,
                settings = currentSettings,
                previousContext = prevContext
            )
            _uiState.update { state ->
                val updated = state.committedLines.map { line ->
                    if (line.id == lineId) {
                        line.copy(
                            translatedText = result.translatedText,
                            providerTag = result.providerTag,
                            targetLanguage = currentSettings.targetLanguage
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

    fun openBibleReference(reference: BibleReference) {
        _uiState.update { it.copy(bibleSheetState = BibleSheetState.Loading(reference)) }
        viewModelScope.launch {
            runCatching {
                bibleRepository.lookupReference(reference, settings.value)
            }.onSuccess { result ->
                _uiState.update { it.copy(bibleSheetState = BibleSheetState.Loaded(result)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        bibleSheetState = BibleSheetState.Error(
                            reference,
                            err.message ?: "Unable to load Bible verse"
                        )
                    )
                }
            }
        }
    }

    fun closeBibleSheet() {
        _uiState.update { it.copy(bibleSheetState = BibleSheetState.Hidden) }
    }

    fun updateSongSearch(query: String) {
        _uiState.update { it.copy(songSearchQuery = query) }
        viewModelScope.launch {
            val filtered = songsRepository.search(query)
            _uiState.update { it.copy(songs = filtered) }
        }
    }

    fun saveSong(song: SongEntry) {
        viewModelScope.launch {
            songsRepository.saveSong(song)
            val updated = songsRepository.search(_uiState.value.songSearchQuery)
            _uiState.update {
                it.copy(songs = updated, bannerMessage = "Saved '${song.title}'")
            }
        }
    }

    fun deleteSong(songId: String) {
        viewModelScope.launch {
            songsRepository.deleteSong(songId)
            val updated = songsRepository.search(_uiState.value.songSearchQuery)
            _uiState.update { it.copy(songs = updated, bannerMessage = "Song removed") }
        }
    }

    fun importSongsFromJson(jsonText: String) {
        viewModelScope.launch {
            runCatching { songsRepository.importFromJson(jsonText) }
                .onSuccess { count ->
                    val updated = songsRepository.search(_uiState.value.songSearchQuery)
                    _uiState.update {
                        it.copy(songs = updated, bannerMessage = "Imported $count song(s).")
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(bannerMessage = "Import failed: ${err.message}")
                    }
                }
        }
    }

    fun syncSongsFromUrl(url: String) {
        if (_uiState.value.isSyncingSongs) return
        viewModelScope.launch {
            preferences.updateSongsSyncUrl(url)
            _uiState.update { it.copy(isSyncingSongs = true) }
            runCatching { songsRepository.syncFromUrl(url) }
                .onSuccess { count ->
                    val updated = songsRepository.search(_uiState.value.songSearchQuery)
                    _uiState.update {
                        it.copy(
                            isSyncingSongs = false,
                            songs = updated,
                            bannerMessage = "Synced $count song(s) from GitHub/URL."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSyncingSongs = false,
                            bannerMessage = "Song sync failed: ${err.message}"
                        )
                    }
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

    fun updateTargetLanguage(language: TargetLanguage) {
        viewModelScope.launch {
            preferences.updateTargetLanguage(language)
            refreshPackStatusesFor(language)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.updateThemeMode(mode) }
    }

    fun updateAccentColor(accent: AccentColorOption) {
        viewModelScope.launch { preferences.updateAccentColor(accent) }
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

    fun updateFontSize(sizeSp: Float) {
        viewModelScope.launch { preferences.updateFontSize(sizeSp) }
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
