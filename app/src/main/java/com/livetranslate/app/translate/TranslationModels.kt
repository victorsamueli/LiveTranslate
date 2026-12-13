package com.livetranslate.app.translate

enum class TranslationMode(val label: String) {
    OFFLINE_ONLY("Offline (ML Kit)"),
    HYBRID_GEMINI("Hybrid (Gemini + ML Kit Fallback)"),
    ONLINE_ONLY("Online (Gemini Only)")
}

data class TranscriptLine(
    val id: Long,
    val englishText: String,
    val translatedText: String,
    val isFinal: Boolean,
    val providerTag: String,
    val targetLanguage: TargetLanguage = TargetLanguage.TAMIL
)

data class TranslationResult(
    val translatedText: String,
    val providerTag: String,
    val fellBackToOffline: Boolean = false,
    val warning: String? = null
)
