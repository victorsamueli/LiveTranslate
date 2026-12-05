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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.livetranslate.app.asr.ModelDownloadState
import com.livetranslate.app.audio.AudioInputPreference
import com.livetranslate.app.translate.TranslationMode
import com.livetranslate.app.translate.UserSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    asrModelState: ModelDownloadState,
    isMlKitReady: Boolean,
    isDownloadingModels: Boolean,
    onDismiss: () -> Unit,
    onUpdateMode: (TranslationMode) -> Unit,
    onSaveGeminiConfig: (String, String) -> Unit,
    onUpdateAudioPref: (AudioInputPreference) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateKeepScreenOn: (Boolean) -> Unit,
    onDownloadModels: () -> Unit
) {
    var apiKeyDraft by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var modelDraft by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Interpreter Settings",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(text = "Translation Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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

            HorizontalDivider()

            Text(
                text = "Online Gemini API (Free Tier via Google AI Studio)",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                label = { Text("Gemini API Key") },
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

            HorizontalDivider()

            Text(text = "Audio Input Routing", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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

            HorizontalDivider()

            Text(
                text = "Tamil Font Size: ${settings.tamilFontSizeSp.toInt()} sp",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
            Slider(
                value = settings.tamilFontSizeSp,
                onValueChange = onUpdateFontSize,
                valueRange = 18f..44f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Keep Screen On While Open", fontSize = 14.sp)
                Switch(
                    checked = settings.keepScreenOn,
                    onCheckedChange = onUpdateKeepScreenOn
                )
            }

            HorizontalDivider()

            Text(
                text = "Offline Models: ASR=${if (asrModelState is ModelDownloadState.Ready) "Ready" else "Missing"}, ML Kit Tamil=${if (isMlKitReady) "Ready" else "Missing"}",
                fontSize = 13.sp
            )
            TextButton(
                onClick = onDownloadModels,
                enabled = !isDownloadingModels
            ) {
                Text("Download / Verify Offline Models")
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
