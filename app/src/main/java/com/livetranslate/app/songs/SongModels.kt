package com.livetranslate.app.songs

import com.livetranslate.app.translate.TargetLanguage

data class SongEntry(
    val id: String,
    val songNumber: String,
    val title: String,
    val englishLyrics: String,
    val translations: Map<String, String>, // keys: "ta", "ml", "te", "kn", "hi"
    val tags: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun lyricsFor(language: TargetLanguage): String {
        return translations[language.code]?.trim().orEmpty()
    }
}
