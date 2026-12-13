package com.livetranslate.app.translate

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.livetranslate.app.audio.AudioInputPreference
import com.livetranslate.app.ui.theme.AccentColorOption
import com.livetranslate.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "live_translate_prefs")

data class UserSettings(
    val translationMode: TranslationMode = TranslationMode.OFFLINE_ONLY,
    val targetLanguage: TargetLanguage = TargetLanguage.TAMIL,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColorOption = AccentColorOption.TEAL,
    val geminiApiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL,
    val audioInputPreference: AudioInputPreference = AudioInputPreference.AUTO_USB_FIRST,
    val teleprompterFontSizeSp: Float = 28f,
    val keepScreenOn: Boolean = true,
    val songsSyncUrl: String = DEFAULT_SONGS_SYNC_URL
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"
        const val DEFAULT_SONGS_SYNC_URL =
            "https://raw.githubusercontent.com/victorsamueli/LiveTranslate/main/songs_sample.json"
    }
}

class AppPreferences(private val context: Context) {

    private object Keys {
        val TRANSLATION_MODE = stringPreferencesKey("translation_mode")
        val TARGET_LANGUAGE = stringPreferencesKey("target_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val AUDIO_INPUT_PREF = stringPreferencesKey("audio_input_pref")
        val TELEPROMPTER_FONT_SIZE = floatPreferencesKey("tamil_font_size_sp")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SONGS_SYNC_URL = stringPreferencesKey("songs_sync_url")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            translationMode = prefs[Keys.TRANSLATION_MODE]
                ?.let { runCatching { TranslationMode.valueOf(it) }.getOrNull() }
                ?: TranslationMode.OFFLINE_ONLY,
            targetLanguage = prefs[Keys.TARGET_LANGUAGE]
                ?.let { runCatching { TargetLanguage.valueOf(it) }.getOrNull() }
                ?: TargetLanguage.TAMIL,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            accentColor = prefs[Keys.ACCENT_COLOR]
                ?.let { runCatching { AccentColorOption.valueOf(it) }.getOrNull() }
                ?: AccentColorOption.TEAL,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            geminiModel = prefs[Keys.GEMINI_MODEL]
                ?.takeIf { it.isNotBlank() }
                ?: UserSettings.DEFAULT_GEMINI_MODEL,
            audioInputPreference = prefs[Keys.AUDIO_INPUT_PREF]
                ?.let { runCatching { AudioInputPreference.valueOf(it) }.getOrNull() }
                ?: AudioInputPreference.AUTO_USB_FIRST,
            teleprompterFontSizeSp = (prefs[Keys.TELEPROMPTER_FONT_SIZE] ?: 28f).coerceIn(18f, 44f),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            songsSyncUrl = prefs[Keys.SONGS_SYNC_URL]
                ?.takeIf { it.isNotBlank() }
                ?: UserSettings.DEFAULT_SONGS_SYNC_URL
        )
    }

    suspend fun updateTranslationMode(mode: TranslationMode) {
        context.dataStore.edit { it[Keys.TRANSLATION_MODE] = mode.name }
    }

    suspend fun updateTargetLanguage(language: TargetLanguage) {
        context.dataStore.edit { it[Keys.TARGET_LANGUAGE] = language.name }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAccentColor(accent: AccentColorOption) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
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

    suspend fun updateFontSize(sizeSp: Float) {
        context.dataStore.edit { it[Keys.TELEPROMPTER_FONT_SIZE] = sizeSp.coerceIn(18f, 44f) }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun updateSongsSyncUrl(url: String) {
        context.dataStore.edit {
            it[Keys.SONGS_SYNC_URL] = url.trim().ifEmpty { UserSettings.DEFAULT_SONGS_SYNC_URL }
        }
    }
}
