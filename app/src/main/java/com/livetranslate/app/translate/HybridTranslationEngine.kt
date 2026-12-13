package com.livetranslate.app.translate

import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates offline ML Kit translation and optional Gemini API translation across
 * Tamil, Malayalam, Telugu, Kannada, and Hindi:
 * - Live drafts always use offline ML Kit for zero-quota, ultra-low-latency updates.
 * - Committed sentences use Gemini when Hybrid/Online is active and configured,
 *   automatically falling back to ML Kit if offline or rate-limited (HTTP 429).
 */
class HybridTranslationEngine(
    private val mlKitTranslator: MlKitTranslator = MlKitTranslator(),
    private val geminiTranslator: GeminiTranslator = GeminiTranslator()
) {
    private val geminiCooldownUntilMs = AtomicLong(0L)

    suspend fun isOfflineModelReady(language: TargetLanguage): Boolean =
        mlKitTranslator.isModelDownloaded(language)

    suspend fun ensureOfflineModelReady(language: TargetLanguage) {
        mlKitTranslator.ensureModelDownloaded(language)
    }

    suspend fun translateDraft(englishText: String, language: TargetLanguage): TranslationResult {
        if (!language.supportsOfflineMlKit) {
            return TranslationResult("", "Gemini on pause")
        }
        val translated = runCatching { mlKitTranslator.translate(englishText, language) }
            .getOrElse { return TranslationResult("", "ML Kit (loading)", warning = it.message) }
        return TranslationResult(translatedText = translated, providerTag = "ML Kit")
    }

    suspend fun translateFinal(
        englishText: String,
        settings: UserSettings,
        previousContext: String
    ): TranslationResult {
        val mode = settings.translationMode
        val language = settings.targetLanguage
        val now = System.currentTimeMillis()
        val canTryGemini = mode != TranslationMode.OFFLINE_ONLY &&
            settings.geminiApiKey.isNotBlank() &&
            now >= geminiCooldownUntilMs.get()

        if (canTryGemini) {
            when (val res = geminiTranslator.translate(
                englishText = englishText,
                targetLanguage = language,
                apiKey = settings.geminiApiKey,
                model = settings.geminiModel,
                previousContext = previousContext
            )) {
                is GeminiResult.Success -> {
                    return TranslationResult(
                        translatedText = res.translatedText,
                        providerTag = "Gemini"
                    )
                }
                is GeminiResult.Failure -> {
                    if (res.isRateLimit) {
                        geminiCooldownUntilMs.set(now + 30_000L)
                    }
                    if (mode == TranslationMode.ONLINE_ONLY || !language.supportsOfflineMlKit) {
                        return TranslationResult(
                            translatedText = "[Online error: ${res.reason}]",
                            providerTag = "Gemini Error",
                            warning = res.reason
                        )
                    }
                    val fallback = runCatching { mlKitTranslator.translate(englishText, language) }
                        .getOrDefault("[Download ${language.englishName} offline pack in Settings]")
                    return TranslationResult(
                        translatedText = fallback,
                        providerTag = "ML Kit (Fallback)",
                        fellBackToOffline = true,
                        warning = res.reason
                    )
                }
            }
        }

        if (mode == TranslationMode.ONLINE_ONLY && settings.geminiApiKey.isBlank()) {
            return TranslationResult(
                translatedText = "[Add Gemini API key in Settings or switch to Offline/Hybrid]",
                providerTag = "No API Key",
                warning = "Missing Gemini API key"
            )
        }

        if (!language.supportsOfflineMlKit) {
            return TranslationResult(
                translatedText = "[${language.englishName} live translate requires Hybrid/Online + Gemini key in Settings]",
                providerTag = "Online Needed",
                warning = "ML Kit does not bundle ${language.englishName}"
            )
        }

        val offline = runCatching { mlKitTranslator.translate(englishText, language) }
            .getOrElse {
                return TranslationResult(
                    translatedText = "[Download ${language.englishName} offline pack in Settings]",
                    providerTag = "ML Kit Missing",
                    warning = it.message
                )
            }
        return TranslationResult(translatedText = offline, providerTag = "ML Kit")
    }

    fun close() {
        mlKitTranslator.close()
    }
}
