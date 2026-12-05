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
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.livetranslate.app.translate.TranscriptLine
import com.livetranslate.app.translate.TranslationMode
import com.livetranslate.app.translate.UserSettings

private val BgDark = Color(0xFF0A0D12)
private val CardDark = Color(0xFF131923)
private val DraftCardDark = Color(0xFF182232)
private val AccentTeal = Color(0xFF2DD4BF)
private val AccentAmber = Color(0xFFFBBF24)
private val ClipRed = Color(0xFFEF4444)
private val EnglishMuted = Color(0xFF93A1B8)
private val TamilWhite = Color(0xFFF8FAFC)

@Composable
fun TeleprompterScreen(
    uiState: MainUiState,
    settings: UserSettings,
    audioStatus: AudioInputStatus,
    isCapturing: Boolean,
    onToggleCapture: () -> Unit,
    onToggleFreeze: () -> Unit,
    onClear: () -> Unit,
    onCycleMode: () -> Unit,
    onDownloadModels: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val listState = rememberLazyListState()
    val totalItems = uiState.committedLines.size + if (uiState.liveDraft != null) 1 else 0

    LaunchedEffect(totalItems, uiState.liveDraft?.englishText, uiState.freezeScroll) {
        if (!uiState.freezeScroll && totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .systemBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        TopStatusBar(
            audioStatus = audioStatus,
            isCapturing = isCapturing,
            mode = settings.translationMode,
            onCycleMode = onCycleMode,
            onOpenSettings = onOpenSettings
        )

        val needsModelSetup = uiState.asrModelState !is ModelDownloadState.Ready || !uiState.isMlKitReady
        if (needsModelSetup || uiState.isDownloadingModels) {
            Spacer(modifier = Modifier.height(8.dp))
            ModelSetupBanner(
                asrState = uiState.asrModelState,
                isMlKitReady = uiState.isMlKitReady,
                isDownloading = uiState.isDownloadingModels,
                statusMessage = uiState.modelStatusMessage,
                onDownloadClick = onDownloadModels
            )
        }

        val banner = audioStatus.errorMessage ?: uiState.bannerMessage
        if (!banner.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = Color(0xFF281B18),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismissBanner() }
            ) {
                Text(
                    text = banner,
                    color = AccentAmber,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (uiState.committedLines.isEmpty() && uiState.liveDraft == null) {
                EmptyTeleprompterHint(
                    isReady = uiState.asrModelState is ModelDownloadState.Ready,
                    isCapturing = isCapturing,
                    isUsbConnected = audioStatus.isUsbConnected
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.committedLines, key = { it.id }) { line ->
                        TranscriptCard(
                            line = line,
                            tamilFontSizeSp = settings.tamilFontSizeSp,
                            isDraft = false
                        )
                    }
                    uiState.liveDraft?.let { draft ->
                        item(key = "live-draft") {
                            TranscriptCard(
                                line = draft,
                                tamilFontSizeSp = settings.tamilFontSizeSp,
                                isDraft = true
                            )
                        }
                    }
                }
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

@Composable
private fun TopStatusBar(
    audioStatus: AudioInputStatus,
    isCapturing: Boolean,
    mode: TranslationMode,
    onCycleMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = CardDark,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (audioStatus.isUsingUsb) Icons.Default.Usb else Icons.Default.Mic,
                    contentDescription = null,
                    tint = if (audioStatus.isUsingUsb) AccentTeal else EnglishMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = audioStatus.activeSourceLabel,
                    color = if (audioStatus.isUsingUsb) AccentTeal else TamilWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { onCycleMode() }
                ) {
                    Text(
                        text = when (mode) {
                            TranslationMode.OFFLINE_ONLY -> "Offline"
                            TranslationMode.HYBRID_GEMINI -> "Hybrid"
                            TranslationMode.ONLINE_ONLY -> "Gemini"
                        },
                        color = AccentAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TamilWhite
                    )
                }
            }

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
                                !isCapturing -> Color(0xFF475569)
                                audioStatus.isClipping -> ClipRed
                                else -> AccentTeal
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
                    color = if (audioStatus.isClipping) ClipRed else AccentTeal,
                    trackColor = Color(0xFF1E293B)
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
                    color = if (audioStatus.isClipping) ClipRed else EnglishMuted,
                    fontSize = 11.sp,
                    fontWeight = if (audioStatus.isClipping) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ModelSetupBanner(
    asrState: ModelDownloadState,
    isMlKitReady: Boolean,
    isDownloading: Boolean,
    statusMessage: String?,
    onDownloadClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162032)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "One-Time Offline Model Setup",
                color = TamilWhite,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Downloads English streaming ASR (~73 MB) + Tamil ML Kit (~30 MB) so your Pixel 10a works even without internet.",
                color = EnglishMuted,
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
                        color = AccentTeal
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AccentTeal
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = label, color = AccentTeal, fontSize = 12.sp)
            } else {
                Button(
                    onClick = onDownloadClick,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentTeal),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = BgDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val missingLabel = when {
                        asrState !is ModelDownloadState.Ready && !isMlKitReady ->
                            "Download Offline Models (~103 MB)"
                        asrState !is ModelDownloadState.Ready ->
                            "Download English ASR Model (~73 MB)"
                        else ->
                            "Download Tamil Offline Pack (~30 MB)"
                    }
                    Text(text = missingLabel, color = BgDark, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TranscriptCard(
    line: TranscriptLine,
    tamilFontSizeSp: Float,
    isDraft: Boolean
) {
    val containerColor = if (isDraft) DraftCardDark else CardDark
    val borderMod = if (isDraft) {
        Modifier.border(1.dp, AccentAmber.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = line.englishText,
                color = EnglishMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isDraft) "LIVE" else line.providerTag,
                color = if (isDraft) AccentAmber else Color(0xFF64748B),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = line.tamilText.ifBlank { "…" },
            color = if (isDraft) Color(0xFFE2E8F0) else TamilWhite,
            fontSize = tamilFontSizeSp.sp,
            lineHeight = (tamilFontSizeSp * 1.38f).sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyTeleprompterHint(
    isReady: Boolean,
    isCapturing: Boolean,
    isUsbConnected: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = when {
                    !isReady -> "Tap 'Download Offline Models' above to get started."
                    isCapturing -> "Listening… English + Tamil teleprompter lines will appear here."
                    isUsbConnected -> "USB-C audio adapter detected. Tap Start to begin live translation."
                    else -> "Plug in your USB-C Y-splitter or tap Start to test with your phone mic."
                },
                color = EnglishMuted,
                fontSize = 16.sp,
                lineHeight = 22.sp
            )
        }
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onToggleCapture,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCapturing) ClipRed else AccentTeal
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
        ) {
            Icon(
                imageVector = if (isCapturing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = if (isCapturing) TamilWhite else BgDark
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCapturing) "Pause" else "Start Listening",
                color = if (isCapturing) TamilWhite else BgDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = onToggleFreeze,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(54.dp)
        ) {
            Icon(
                imageVector = if (freezeScroll) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription = "Freeze Scroll",
                tint = if (freezeScroll) AccentAmber else TamilWhite
            )
        }

        OutlinedButton(
            onClick = onClear,
            enabled = hasContent,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(54.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ClearAll,
                contentDescription = "Clear",
                tint = if (hasContent) TamilWhite else Color(0xFF475569)
            )
        }
    }
}
