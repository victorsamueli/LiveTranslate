package com.livetranslate.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livetranslate.app.bible.BibleLookupResult
import com.livetranslate.app.bible.BibleReference
import com.livetranslate.app.ui.theme.LocalLiveColors

sealed interface BibleSheetState {
    data object Hidden : BibleSheetState
    data class Loading(val reference: BibleReference) : BibleSheetState
    data class Loaded(val result: BibleLookupResult) : BibleSheetState
    data class Error(val reference: BibleReference, val message: String) : BibleSheetState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleVerseSheet(
    state: BibleSheetState,
    isDownloadingPack: Boolean,
    fontSizeSp: Float,
    onDownloadBiblePack: () -> Unit,
    onDismiss: () -> Unit
) {
    if (state is BibleSheetState.Hidden) return
    val colors = LocalLiveColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state) {
                is BibleSheetState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                        Text(
                            text = "Opening ${state.reference.displayLabel()}...",
                            color = colors.primaryText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                is BibleSheetState.Error -> {
                    Text(
                        text = state.reference.displayLabel(),
                        color = colors.bibleHighlight,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = state.message, color = colors.secondaryText, fontSize = 14.sp)
                }

                is BibleSheetState.Loaded -> {
                    val res = state.result
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = colors.bibleHighlight
                            )
                            Column {
                                Text(
                                    text = buildString {
                                        append(res.localizedBookTitle)
                                        append(" ")
                                        append(res.reference.chapter)
                                        res.reference.startVerse?.let { sv ->
                                            append(":$sv")
                                            res.reference.endVerse?.takeIf { it > sv }?.let { ev ->
                                                append("-$ev")
                                            }
                                        }
                                    },
                                    color = colors.primaryText,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${res.reference.displayLabel()} • ${res.sourceLabel}",
                                    color = colors.secondaryText,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            color = colors.accent.copy(alpha = 0.16f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = res.targetLanguage.nativeName,
                                color = colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (res.isOfflinePackMissing) {
                        Button(
                            onClick = onDownloadBiblePack,
                            enabled = !isDownloadingPack,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = colors.onAccent
                            )
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(
                                text = if (isDownloadingPack) {
                                    "Downloading ${res.targetLanguage.englishName} Bible..."
                                } else {
                                    "Download ${res.targetLanguage.englishName} Offline Bible"
                                },
                                color = colors.onAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (res.targetVerses.isNotEmpty()) {
                        val displaySize = (fontSizeSp * 0.88f).coerceIn(18f, 34f)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            res.targetVerses.forEach { row ->
                                Text(
                                    text = "${row.verseNumber}. ${row.text}",
                                    color = colors.primaryText,
                                    fontSize = displaySize.sp,
                                    lineHeight = (displaySize * 1.4f).sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (res.englishVerses.isNotEmpty()) {
                        HorizontalDivider(color = colors.divider)
                        Text(
                            text = "English Reference (WEB)",
                            color = colors.subtleText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            res.englishVerses.forEach { row ->
                                Text(
                                    text = "${row.verseNumber}. ${row.text}",
                                    color = colors.secondaryText,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }

                BibleSheetState.Hidden -> Unit
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
