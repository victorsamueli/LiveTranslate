package com.livetranslate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livetranslate.app.asr.ModelDownloadState
import com.livetranslate.app.audio.AudioInputPreference
import com.livetranslate.app.translate.TargetLanguage
import com.livetranslate.app.translate.TranslationMode
import com.livetranslate.app.translate.UserSettings
import com.livetranslate.app.ui.theme.AccentColorOption
import com.livetranslate.app.ui.theme.LocalLiveColors
import com.livetranslate.app.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    asrModelState: ModelDownloadState,
    isMlKitReadyForLang: Boolean,
    isBibleReadyForLang: Boolean,
    isEnglishBibleReady: Boolean,
    isDownloadingModels: Boolean,
    isDownloadingBible: Boolean,
    onDismiss: () -> Unit,
    onUpdateTargetLanguage: (TargetLanguage) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateAccentColor: (AccentColorOption) -> Unit,
    onUpdateMode: (TranslationMode) -> Unit,
    onSaveGeminiConfig: (String, String) -> Unit,
    onUpdateAudioPref: (AudioInputPreference) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateKeepScreenOn: (Boolean) -> Unit,
    onDownloadModels: () -> Unit,
    onDownloadBiblePack: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val colors = LocalLiveColors.current
    var apiKeyDraft by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var modelDraft by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Companion Buddy Settings",
                color = colors.primaryText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Translated Language",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TargetLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.targetLanguage == lang,
                        onClick = { onUpdateTargetLanguage(lang) },
                        label = { Text("${lang.englishName} (${lang.nativeName})") }
                    )
                }
            }

            HorizontalDivider(color = colors.divider)

            Text(
                text = "Theme & Accent Color",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { tm ->
                    FilterChip(
                        selected = settings.themeMode == tm,
                        onClick = { onUpdateThemeMode(tm) },
                        label = { Text(tm.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccentColorOption.entries.forEach { option ->
                    val swatch = if (colors.isDark) option.darkPrimary else option.lightPrimary
                    val isSelected = settings.accentColor == option
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.dp, colors.primaryText, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onUpdateAccentColor(option) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = option.label,
                                tint = if (colors.isDark) Color.Black else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.divider)

            Text(
                text = "Translation Engine",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TranslationMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.translationMode == mode,
                        onClick = { onUpdateMode(mode) },
                        label = { Text(mode.label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                label = { Text("Gemini API Key (Free AI Studio)") },
                placeholder = { Text("Paste AIza... key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = modelDraft,
                onValueChange = { modelDraft = it },
                label = { Text("Gemini Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onSaveGeminiConfig(apiKeyDraft, modelDraft) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Gemini Config")
            }

            HorizontalDivider(color = colors.divider)

            Text(
                text = "Audio Input Routing",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AudioInputPreference.entries.forEach { pref ->
                    FilterChip(
                        selected = settings.audioInputPreference == pref,
                        onClick = { onUpdateAudioPref(pref) },
                        label = { Text(pref.label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider(color = colors.divider)

            Text(
                text = "Teleprompter & Reader Font Size: ${settings.teleprompterFontSizeSp.toInt()} sp",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Slider(
                value = settings.teleprompterFontSizeSp,
                onValueChange = onUpdateFontSize,
                valueRange = 18f..44f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Keep Screen On While Open", color = colors.primaryText, fontSize = 14.sp)
                Switch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = onUpdateKeepScreenOn
                )
            }

            HorizontalDivider(color = colors.divider)

            Text(
                text = "Offline Packs (${settings.targetLanguage.englishName})",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            val mlKitStatus = when {
                !settings.targetLanguage.supportsOfflineMlKit -> "Uses Gemini Online (not in ML Kit)"
                isMlKitReadyForLang -> "Ready"
                else -> "Missing"
            }
            Text(
                text = "• English ASR: ${if (asrModelState is ModelDownloadState.Ready) "Ready" else "Missing"}\n" +
                    "• ${settings.targetLanguage.englishName} ML Kit: $mlKitStatus\n" +
                    "• ${settings.targetLanguage.englishName} Bible: ${if (isBibleReadyForLang) "Ready" else "Not downloaded"} " +
                    "(EN Bible: ${if (isEnglishBibleReady) "Ready" else "Not downloaded"})",
                color = colors.secondaryText,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onDownloadModels,
                    enabled = !isDownloadingModels,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ASR + ML Kit")
                }
                TextButton(
                    onClick = onDownloadBiblePack,
                    enabled = !isDownloadingBible,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isDownloadingBible) "Downloading..." else "Offline Bible")
                }
            }

            HorizontalDivider(color = colors.divider)

            Text(
                text = "GitHub & Community Suggestions",
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Text(
                text = "View source, grab APK updates, or submit song requests and feature ideas.",
                color = colors.secondaryText,
                fontSize = 12.sp
            )
            OutlinedButton(
                onClick = { onOpenUrl(GITHUB_REPO_URL) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Code, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open GitHub Repository")
            }
            Button(
                onClick = { onOpenUrl(GITHUB_SUGGESTIONS_URL) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Feedback, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add a Suggestion / Request Feature")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private const val GITHUB_REPO_URL = "https://github.com/victorsamueli/LiveTranslate"
private const val GITHUB_SUGGESTIONS_URL =
    "https://github.com/victorsamueli/LiveTranslate/issues/new?labels=enhancement&title=Suggestion%3A+"
