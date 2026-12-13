package com.livetranslate.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livetranslate.app.songs.SongEntry
import com.livetranslate.app.translate.TargetLanguage
import com.livetranslate.app.ui.theme.LocalLiveColors
import java.util.UUID

@Composable
fun SongsTabContent(
    songs: List<SongEntry>,
    searchQuery: String,
    targetLanguage: TargetLanguage,
    fontSizeSp: Float,
    isSyncing: Boolean,
    defaultSyncUrl: String,
    onSearchChange: (String) -> Unit,
    onSaveSong: (SongEntry) -> Unit,
    onDeleteSong: (String) -> Unit,
    onImportJsonClick: () -> Unit,
    onSyncUrl: (String) -> Unit
) {
    val colors = LocalLiveColors.current
    var activeSong by remember { mutableStateOf<SongEntry?>(null) }
    var editingSong by remember { mutableStateOf<SongEntry?>(null) }
    var showAddEditor by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            placeholder = { Text("Search song title, #, tags, or lyrics...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { showAddEditor = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onImportJsonClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Import", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { showSyncDialog = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CloudSync, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Sync", fontSize = 12.sp)
            }
        }

        if (isSyncing) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = colors.accent
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (songs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isBlank()) {
                        "No songs yet. Tap Add, Import JSON, or Sync from GitHub."
                    } else {
                        "No songs matched \"$searchQuery\"."
                    },
                    color = colors.secondaryText,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(songs, key = { it.id }) { song ->
                    val hasTranslation = song.lyricsFor(targetLanguage).isNotBlank()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceCard)
                            .clickable { activeSong = song }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (song.songNumber.isNotBlank()) {
                                    Surface(
                                        color = colors.accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "#${song.songNumber}",
                                            color = colors.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = song.title,
                                    color = colors.primaryText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                color = if (hasTranslation) {
                                    colors.accent.copy(alpha = 0.14f)
                                } else {
                                    colors.surfaceElevated
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (hasTranslation) targetLanguage.nativeName else "EN Only",
                                    color = if (hasTranslation) colors.accent else colors.subtleText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val previewText = song.lyricsFor(targetLanguage)
                            .ifBlank { song.englishLyrics }
                            .lineSequence()
                            .take(2)
                            .joinToString(" / ")
                        if (previewText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = previewText,
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    activeSong?.let { selected ->
        SongReaderSheet(
            song = selected,
            targetLanguage = targetLanguage,
            fontSizeSp = fontSizeSp,
            onEdit = {
                activeSong = null
                editingSong = selected
            },
            onDelete = {
                activeSong = null
                onDeleteSong(selected.id)
            },
            onDismiss = { activeSong = null }
        )
    }

    if (showAddEditor || editingSong != null) {
        SongEditorDialog(
            initial = editingSong,
            targetLanguage = targetLanguage,
            onSave = { saved ->
                showAddEditor = false
                editingSong = null
                onSaveSong(saved)
            },
            onDismiss = {
                showAddEditor = false
                editingSong = null
            }
        )
    }

    if (showSyncDialog) {
        var urlDraft by remember { mutableStateOf(defaultSyncUrl) }
        AlertDialog(
            onDismissRequest = { showSyncDialog = false },
            title = { Text("Sync Songs from GitHub / URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a raw JSON URL (default points to songs_sample.json in your GitHub repo):",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSyncDialog = false
                        onSyncUrl(urlDraft)
                    }
                ) {
                    Text("Sync Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSyncDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongReaderSheet(
    song: SongEntry,
    targetLanguage: TargetLanguage,
    fontSizeSp: Float,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLiveColors.current
    val translatedLyrics = song.lyricsFor(targetLanguage)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (song.songNumber.isNotBlank()) "#${song.songNumber} • ${song.title}" else song.title,
                        color = colors.primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (song.tags.isNotBlank()) {
                        Text(text = song.tags, color = colors.subtleText, fontSize = 12.sp)
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit song", tint = colors.accent)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete song", tint = colors.clipDanger)
                    }
                }
            }

            if (translatedLyrics.isNotBlank()) {
                Text(
                    text = "${targetLanguage.englishName} (${targetLanguage.nativeName})",
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val readerSize = (fontSizeSp * 0.9f).coerceIn(18f, 34f)
                Text(
                    text = translatedLyrics,
                    color = colors.primaryText,
                    fontSize = readerSize.sp,
                    lineHeight = (readerSize * 1.45f).sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                Text(
                    text = "No pre-translated ${targetLanguage.englishName} lyrics stored for this song yet.",
                    color = colors.secondaryText,
                    fontSize = 14.sp
                )
            }

            if (song.englishLyrics.isNotBlank()) {
                HorizontalDivider(color = colors.divider)
                Text(
                    text = "English Lyrics",
                    color = colors.subtleText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = song.englishLyrics,
                    color = colors.secondaryText,
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SongEditorDialog(
    initial: SongEntry?,
    targetLanguage: TargetLanguage,
    onSave: (SongEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLiveColors.current
    var number by remember { mutableStateOf(initial?.songNumber.orEmpty()) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var tags by remember { mutableStateOf(initial?.tags.orEmpty()) }
    var english by remember { mutableStateOf(initial?.englishLyrics.orEmpty()) }
    var translated by remember { mutableStateOf(initial?.lyricsFor(targetLanguage).orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Pre-Translated Song" else "Edit Song") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("#") },
                        singleLine = true,
                        modifier = Modifier.width(80.dp)
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = english,
                    onValueChange = { english = it },
                    label = { Text("English Lyrics") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = translated,
                    onValueChange = { translated = it },
                    label = { Text("${targetLanguage.englishName} (${targetLanguage.nativeName}) Lyrics") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                onClick = {
                    val mergedTranslations = (initial?.translations ?: emptyMap()).toMutableMap()
                    if (translated.isNotBlank()) {
                        mergedTranslations[targetLanguage.code] = translated.trim()
                    } else {
                        mergedTranslations.remove(targetLanguage.code)
                    }
                    onSave(
                        SongEntry(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            songNumber = number.trim(),
                            title = title.trim(),
                            englishLyrics = english.trim(),
                            translations = mergedTranslations,
                            tags = tags.trim()
                        )
                    )
                }
            ) {
                Text("Save", color = colors.onAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
