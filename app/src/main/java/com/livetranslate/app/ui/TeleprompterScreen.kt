package com.livetranslate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livetranslate.app.asr.ModelDownloadState
import com.livetranslate.app.audio.AudioInputStatus
import com.livetranslate.app.bible.BibleReference
import com.livetranslate.app.songs.SongEntry
import com.livetranslate.app.translate.TargetLanguage
import com.livetranslate.app.translate.TranscriptLine
import com.livetranslate.app.translate.TranslationMode
import com.livetranslate.app.translate.UserSettings
import com.livetranslate.app.ui.theme.LocalLiveColors

@Composable
fun CompanionBuddyScreen(
    uiState: MainUiState,
    settings: UserSettings,
    audioStatus: AudioInputStatus,
    isCapturing: Boolean,
    onSelectTab: (AppTab) -> Unit,
    onSelectTargetLanguage: (TargetLanguage) -> Unit,
    onToggleCapture: () -> Unit,
    onToggleFreeze: () -> Unit,
    onClear: () -> Unit,
    onCycleMode: () -> Unit,
    onDownloadModels: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit,
    onBibleReferenceClick: (BibleReference) -> Unit,
    onSongSearchChange: (String) -> Unit,
    onSaveSong: (SongEntry) -> Unit,
    onDeleteSong: (String) -> Unit,
    onImportSongsClick: () -> Unit,
    onSyncSongsUrl: (String) -> Unit
) {
    val colors = LocalLiveColors.current

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            NavigationBar(containerColor = colors.surfaceCard) {
                NavigationBarItem(
                    selected = uiState.selectedTab == AppTab.SONGS,
                    onClick = { onSelectTab(AppTab.SONGS) },
                    icon = { Icon(Icons.Default.LibraryMusic, contentDescription = null) },
                    label = { Text(AppTab.SONGS.label) }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == AppTab.TRANSCRIPT,
                    onClick = { onSelectTab(AppTab.TRANSCRIPT) },
                    icon = { Icon(Icons.AutoMirrored.Filled.Article, contentDescription = null) },
                    label = { Text(AppTab.TRANSCRIPT.label) }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == AppTab.LIVE_TRANSLATE,
                    onClick = { onSelectTab(AppTab.LIVE_TRANSLATE) },
                    icon = { Icon(Icons.Default.Translate, contentDescription = null) },
                    label = { Text(AppTab.LIVE_TRANSLATE.label) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding)
                .systemBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            TopStatusBar(
                audioStatus = audioStatus,
                isCapturing = isCapturing,
                selectedTab = uiState.selectedTab,
                targetLanguage = settings.targetLanguage,
                mode = settings.translationMode,
                onSelectLanguage = onSelectTargetLanguage,
                onCycleMode = onCycleMode,
                onOpenSettings = onOpenSettings
            )

            val needsAsr = uiState.asrModelState !is ModelDownloadState.Ready
            val needsMlKit = uiState.selectedTab == AppTab.LIVE_TRANSLATE &&
                settings.targetLanguage.supportsOfflineMlKit &&
                !uiState.isMlKitReadyForLang
            if (uiState.selectedTab != AppTab.SONGS && (needsAsr || needsMlKit || uiState.isDownloadingModels)) {
                Spacer(modifier = Modifier.height(8.dp))
                ModelSetupBanner(
                    asrState = uiState.asrModelState,
                    isMlKitReady = uiState.isMlKitReadyForLang,
                    targetLanguage = settings.targetLanguage,
                    isDownloading = uiState.isDownloadingModels,
                    statusMessage = uiState.modelStatusMessage,
                    onDownloadClick = onDownloadModels
                )
            }

            val banner = audioStatus.errorMessage ?: uiState.bannerMessage
            if (!banner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = colors.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDismissBanner() }
                ) {
                    Text(
                        text = banner,
                        color = colors.bibleHighlight,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (uiState.selectedTab) {
                AppTab.SONGS -> {
                    SongsTabContent(
                        songs = uiState.songs,
                        searchQuery = uiState.songSearchQuery,
                        targetLanguage = settings.targetLanguage,
                        fontSizeSp = settings.teleprompterFontSizeSp,
                        isSyncing = uiState.isSyncingSongs,
                        defaultSyncUrl = settings.songsSyncUrl,
                        onSearchChange = onSongSearchChange,
                        onSaveSong = onSaveSong,
                        onDeleteSong = onDeleteSong,
                        onImportJsonClick = onImportSongsClick,
                        onSyncUrl = onSyncSongsUrl
                    )
                }

                AppTab.TRANSCRIPT, AppTab.LIVE_TRANSLATE -> {
                    val isEnglishOnly = uiState.selectedTab == AppTab.TRANSCRIPT
                    val totalItems = uiState.committedLines.size + if (uiState.liveDraft != null) 1 else 0

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (totalItems == 0) {
                            EmptyTeleprompterHint(
                                isReady = uiState.asrModelState is ModelDownloadState.Ready,
                                isCapturing = isCapturing,
                                isUsbConnected = audioStatus.isUsbConnected,
                                isEnglishOnly = isEnglishOnly,
                                targetLanguage = settings.targetLanguage
                            )
                        } else {
                            TranscriptFeed(
                                committedLines = uiState.committedLines,
                                liveDraft = uiState.liveDraft,
                                freezeScroll = uiState.freezeScroll,
                                isEnglishOnly = isEnglishOnly,
                                fontSizeSp = settings.teleprompterFontSizeSp,
                                onBibleReferenceClick = onBibleReferenceClick
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    BottomControlDock(
                        isCapturing = isCapturing,
                        freezeScroll = uiState.freezeScroll,
                        hasContent = totalItems > 0,
                        onToggleCapture = onToggleCapture,
                        onToggleFreeze = onToggleFreeze,
                        onClear = onClear
                    )
                }
            }
        }
    }
}

@Composable
private fun TranscriptFeed(
    committedLines: List<TranscriptLine>,
    liveDraft: TranscriptLine?,
    freezeScroll: Boolean,
    isEnglishOnly: Boolean,
    fontSizeSp: Float,
    onBibleReferenceClick: (BibleReference) -> Unit
) {
    val listState = rememberLazyListState()
    val totalItems = committedLines.size + if (liveDraft != null) 1 else 0

    LaunchedEffect(totalItems, liveDraft?.englishText, freezeScroll) {
        if (!freezeScroll && totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(committedLines, key = { it.id }) { line ->
            if (isEnglishOnly) {
                EnglishOnlyCard(
                    line = line,
                    fontSizeSp = fontSizeSp,
                    isDraft = false,
                    onBibleReferenceClick = onBibleReferenceClick
                )
            } else {
                TranslateCard(
                    line = line,
                    fontSizeSp = fontSizeSp,
                    isDraft = false,
                    onBibleReferenceClick = onBibleReferenceClick
                )
            }
        }

        liveDraft?.let { draft ->
            item(key = "live-draft") {
                if (isEnglishOnly) {
                    EnglishOnlyCard(
                        line = draft,
                        fontSizeSp = fontSizeSp,
                        isDraft = true,
                        onBibleReferenceClick = onBibleReferenceClick
                    )
                } else {
                    TranslateCard(
                        line = draft,
                        fontSizeSp = fontSizeSp,
                        isDraft = true,
                        onBibleReferenceClick = onBibleReferenceClick
                    )
                }
            }
        }
    }
}

@Composable
private fun EnglishOnlyCard(
    line: TranscriptLine,
    fontSizeSp: Float,
    isDraft: Boolean,
    onBibleReferenceClick: (BibleReference) -> Unit
) {
    val colors = LocalLiveColors.current
    val containerColor = if (isDraft) colors.draftCard else colors.surfaceCard
    val borderMod = if (isDraft) {
        Modifier.border(1.dp, colors.accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    } else {
        Modifier
    }
    val englishSize = fontSizeSp.coerceIn(18f, 36f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .then(borderMod)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (isDraft) {
            Text(
                text = "LIVE ENGLISH",
                color = colors.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        AnnotatedTranscriptText(
            text = line.englishText,
            color = colors.primaryText,
            fontSize = englishSize.sp,
            lineHeight = (englishSize * 1.38f).sp,
            fontWeight = FontWeight.Medium,
            onBibleReferenceClick = onBibleReferenceClick
        )
    }
}

@Composable
private fun TranslateCard(
    line: TranscriptLine,
    fontSizeSp: Float,
    isDraft: Boolean,
    onBibleReferenceClick: (BibleReference) -> Unit
) {
    val colors = LocalLiveColors.current
    val containerColor = if (isDraft) colors.draftCard else colors.surfaceCard
    val borderMod = if (isDraft) {
        Modifier.border(1.dp, colors.bibleHighlight.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
    } else {
        Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .then(borderMod)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            AnnotatedTranscriptText(
                text = line.englishText,
                color = colors.secondaryText,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                onBibleReferenceClick = onBibleReferenceClick,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isDraft) "LIVE" else line.providerTag,
                color = if (isDraft) colors.bibleHighlight else colors.subtleText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = line.translatedText.ifBlank { "…" },
            color = colors.primaryText,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.38f).sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TopStatusBar(
    audioStatus: AudioInputStatus,
    isCapturing: Boolean,
    selectedTab: AppTab,
    targetLanguage: TargetLanguage,
    mode: TranslationMode,
    onSelectLanguage: (TargetLanguage) -> Unit,
    onCycleMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalLiveColors.current
    var showLangMenu by remember { mutableStateOf(false) }

    Surface(
        color = colors.surfaceCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (audioStatus.isUsingUsb) Icons.Default.Usb else Icons.Default.Mic,
                    contentDescription = null,
                    tint = if (audioStatus.isUsingUsb) colors.accent else colors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedTab == AppTab.SONGS) {
                        "Songs (Mic Paused)"
                    } else {
                        audioStatus.activeSourceLabel
                    },
                    color = if (audioStatus.isUsingUsb && selectedTab != AppTab.SONGS) {
                        colors.accent
                    } else {
                        colors.primaryText
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Box {
                    Surface(
                        color = colors.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { showLangMenu = true }
                    ) {
                        Text(
                            text = targetLanguage.nativeName,
                            color = colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showLangMenu,
                        onDismissRequest = { showLangMenu = false }
                    ) {
                        TargetLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Text("${lang.englishName} (${lang.nativeName})")
                                },
                                onClick = {
                                    showLangMenu = false
                                    onSelectLanguage(lang)
                                }
                            )
                        }
                    }
                }

                if (selectedTab == AppTab.LIVE_TRANSLATE) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = colors.surfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.clickable { onCycleMode() }
                    ) {
                        Text(
                            text = when (mode) {
                                TranslationMode.OFFLINE_ONLY -> "Offline"
                                TranslationMode.HYBRID_GEMINI -> "Hybrid"
                                TranslationMode.ONLINE_ONLY -> "Gemini"
                            },
                            color = colors.bibleHighlight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = colors.primaryText
                    )
                }
            }

            if (selectedTab != AppTab.SONGS) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !isCapturing -> colors.subtleText
                                    audioStatus.isClipping -> colors.clipDanger
                                    else -> colors.accent
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    LinearProgressIndicator(
                        progress = { if (isCapturing) audioStatus.rmsNormalized else 0f },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (audioStatus.isClipping) colors.clipDanger else colors.accent,
                        trackColor = colors.surfaceElevated
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (audioStatus.isClipping) {
                            "CLIPPING!"
                        } else if (isCapturing) {
                            "${audioStatus.dbFs.toInt()} dB"
                        } else {
                            "Paused"
                        },
                        color = if (audioStatus.isClipping) colors.clipDanger else colors.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = if (audioStatus.isClipping) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelSetupBanner(
    asrState: ModelDownloadState,
    isMlKitReady: Boolean,
    targetLanguage: TargetLanguage,
    isDownloading: Boolean,
    statusMessage: String?,
    onDownloadClick: () -> Unit
) {
    val colors = LocalLiveColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surfaceCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "Offline Language Pack Setup",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Downloads English streaming ASR (~73 MB) + ${targetLanguage.englishName} ML Kit (~30 MB) for offline use.",
                color = colors.secondaryText,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (isDownloading) {
                val progress = (asrState as? ModelDownloadState.Downloading)?.progress
                val label = statusMessage
                    ?: (asrState as? ModelDownloadState.Downloading)?.statusText
                    ?: "Downloading..."
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accent
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = label, color = colors.accent, fontSize = 12.sp)
            } else {
                Button(
                    onClick = onDownloadClick,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = colors.onAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val missingLabel = when {
                        asrState !is ModelDownloadState.Ready && !isMlKitReady ->
                            "Download ASR + ${targetLanguage.englishName} (~103 MB)"
                        asrState !is ModelDownloadState.Ready ->
                            "Download English ASR (~73 MB)"
                        else ->
                            "Download ${targetLanguage.englishName} Pack (~30 MB)"
                    }
                    Text(text = missingLabel, color = colors.onAccent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EmptyTeleprompterHint(
    isReady: Boolean,
    isCapturing: Boolean,
    isUsbConnected: Boolean,
    isEnglishOnly: Boolean,
    targetLanguage: TargetLanguage
) {
    val colors = LocalLiveColors.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = when {
                !isReady -> "Tap 'Download' above to set up offline English speech recognition."
                isCapturing && isEnglishOnly ->
                    "Listening… Full-screen English transcript & highlighted Bible references will appear here."
                isCapturing ->
                    "Listening… English + ${targetLanguage.englishName} teleprompter & clickable Bible references will appear here."
                isUsbConnected ->
                    "USB-C audio adapter detected. Tap Start Listening to begin."
                else ->
                    "Plug in your USB-C Y-splitter or tap Start Listening to test with your phone mic."
            },
            color = colors.secondaryText,
            fontSize = 16.sp,
            lineHeight = 23.sp,
            modifier = Modifier.padding(24.dp)
        )
    }
}

@Composable
private fun BottomControlDock(
    isCapturing: Boolean,
    freezeScroll: Boolean,
    hasContent: Boolean,
    onToggleCapture: () -> Unit,
    onToggleFreeze: () -> Unit,
    onClear: () -> Unit
) {
    val colors = LocalLiveColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onToggleCapture,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCapturing) colors.clipDanger else colors.accent
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Icon(
                imageVector = if (isCapturing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = if (isCapturing) Color.White else colors.onAccent
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCapturing) "Pause" else "Start Listening",
                color = if (isCapturing) Color.White else colors.onAccent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = onToggleFreeze,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(52.dp)
        ) {
            Icon(
                imageVector = if (freezeScroll) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = "Freeze Scroll",
                tint = if (freezeScroll) colors.bibleHighlight else colors.primaryText
            )
        }

        OutlinedButton(
            onClick = onClear,
            enabled = hasContent,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ClearAll,
                contentDescription = "Clear",
                tint = if (hasContent) colors.primaryText else colors.subtleText
            )
        }
    }
}
