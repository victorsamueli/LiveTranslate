package com.livetranslate.app.translate

import com.google.mlkit.nl.translate.TranslateLanguage

enum class TargetLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val mlKitCode: String?,
    val bibleJsonFile: String,
    val bibleVersionLabel: String
) {
    TAMIL(
        code = "ta",
        englishName = "Tamil",
        nativeName = "தமிழ்",
        mlKitCode = TranslateLanguage.TAMIL,
        bibleJsonFile = "ta_irvtam.json",
        bibleVersionLabel = "Tamil IRV"
    ),
    MALAYALAM(
        code = "ml",
        englishName = "Malayalam",
        nativeName = "മലയാളം",
        mlKitCode = null, // ML Kit 17.0.3 does not include Malayalam; uses Gemini online (Bible & Songs work offline)
        bibleJsonFile = "ml_irvmal.json",
        bibleVersionLabel = "Malayalam IRV"
    ),
    TELUGU(
        code = "te",
        englishName = "Telugu",
        nativeName = "తెలుగు",
        mlKitCode = TranslateLanguage.TELUGU,
        bibleJsonFile = "te_irvtel.json",
        bibleVersionLabel = "Telugu IRV"
    ),
    KANNADA(
        code = "kn",
        englishName = "Kannada",
        nativeName = "ಕನ್ನಡ",
        mlKitCode = TranslateLanguage.KANNADA,
        bibleJsonFile = "kn_irvkan.json",
        bibleVersionLabel = "Kannada IRV"
    ),
    HINDI(
        code = "hi",
        englishName = "Hindi",
        nativeName = "हिन्दी",
        mlKitCode = TranslateLanguage.HINDI,
        bibleJsonFile = "hi_irvhin.json",
        bibleVersionLabel = "Hindi IRV"
    );

    val supportsOfflineMlKit: Boolean
        get() = mlKitCode != null
}
