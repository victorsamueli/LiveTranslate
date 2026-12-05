package com.livetranslate.app.translate

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.livetranslate.app.audio.AudioInputPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "live_translate_prefs")

data class UserSettings(
    val translationMode: TranslationMode = TranslationMode.OFFLINE_ONLY,
    val geminiApiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val audioInputPreference: AudioInputPreference = AudioInputPreference.AUTO_USB_FIRST,
    val tamilFontSizeSp: Float = 28f,
    val keepScreenOn: Boolean = true
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
    }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val TRANSLATION_MODE = stringPreferencesKey("translation_mode")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val AUDIO_INPUT_PREF = stringPreferencesKey("audio_input_pref")
        val TAMIL_FONT_SIZE = floatPreferencesKey("tamil_font_size_sp")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            translationMode = prefs[Keys.TRANSLATION_MODE]
                ?.let { runCatching { TranslationMode.valueOf(it) }.getOrNull() }
                ?: TranslationMode.OFFLINE_ONLY,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            geminiModel = prefs[Keys.GEMINI_MODEL]
                ?.takeIf { it.isNotBlank() }
                ?: UserSettings.DEFAULT_GEMINI_MODEL,
            audioInputPreference = prefs[Keys.AUDIO_INPUT_PREF]
                ?.let { runCatching { AudioInputPreference.valueOf(it) }.getOrNull() }
                ?: AudioInputPreference.AUTO_USB_FIRST,
            tamilFontSizeSp = (prefs[Keys.TAMIL_FONT_SIZE] ?: 28f).coerceIn(18f, 44f),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true
        )
    }

    suspend fun updateTranslationMode(mode: TranslationMode) {
        context.dataStore.edit { it[Keys.TRANSLATION_MODE] = mode.name }
    }

    suspend fun updateGeminiConfig(apiKey: String, model: String) {
        context.dataStore.edit {
            it[Keys.GEMINI_API_KEY] = apiKey.trim()
            it[Keys.GEMINI_MODEL] = model.trim().ifEmpty { UserSettings.DEFAULT_GEMINI_MODEL }
        }
    }

    suspend fun updateAudioInputPreference(pref: AudioInputPreference) {
        context.dataStore.edit { it[Keys.AUDIO_INPUT_PREF] = pref.name }
    }

    suspend fun updateTamilFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.TAMIL_FONT_SIZE] = sizeSp.coerceIn(18f, 44f) }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }
}
