package com.livetranslate.app.translate

import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates offline ML Kit translation and optional Gemini API translation:
 * - Live drafts always use offline ML Kit for zero-quota, ultra-low-latency updates.
 * - Committed sentences use Gemini when Hybrid/Online is active and configured,
 *   automatically falling back to ML Kit if offline or rate-limited (HTTP 429).
 */
class HybridTranslationEngine(
    private val mlKitTranslator: MlKitTranslator = MlKitTranslator(),
    private val geminiTranslator: GeminiTranslator = GeminiTranslator()
) {
    private val geminiCooldownUntilMs = AtomicLong(0L)

    suspend fun isOfflineModelReady(): Boolean = mlKitTranslator.isModelDownloaded()

    suspend fun ensureOfflineModelReady() {
        mlKitTranslator.ensureModelDownloaded()
    }

    suspend fun translateDraft(englishText: String): TranslationResult {
        val tamil = runCatching { mlKitTranslator.translate(englishText) }
            .getOrElse { return TranslationResult("", "ML Kit (loading)", warning = it.message) }
        return TranslationResult(tamilText = tamil, providerTag = "ML Kit")
    }

    suspend fun translateFinal(
        englishText: String,
        settings: UserSettings,
        previousContext: String
    ): TranslationResult {
        val mode = settings.translationMode
        val now = System.currentTimeMillis()
        val canTryGemini = mode != TranslationMode.OFFLINE_ONLY &&
            settings.geminiApiKey.isNotBlank() &&
            now >= geminiCooldownUntilMs.get()

        if (canTryGemini) {
            when (val res = geminiTranslator.translateToTamil(
                englishText = englishText,
                apiKey = settings.geminiApiKey,
                model = settings.geminiModel,
                previousContext = previousContext
            )) {
                is GeminiResult.Success -> {
                    return TranslationResult(
                        tamilText = res.tamilText,
                        providerTag = "Gemini"
                    )
                }
                is GeminiResult.Failure -> {
                    if (res.isRateLimit) {
                        // Brief 30s cooldown to avoid hammering the free-tier RPM cap.
                        geminiCooldownUntilMs.set(now + 30_000L)
                    }
                    if (mode == TranslationMode.ONLINE_ONLY) {
                        return TranslationResult(
                            tamilText = "[Online error: ${res.reason}]",
                            providerTag = "Gemini Error",
                            warning = res.reason
                        )
                    }
                    // Hybrid mode: seamless fallback to offline ML Kit.
                    val fallback = runCatching { mlKitTranslator.translate(englishText) }
                        .getOrDefault("[Offline model missing]")
                    return TranslationResult(
                        tamilText = fallback,
                        providerTag = "ML Kit (Fallback)",
                        fellBackToOffline = true,
                        warning = res.reason
                    )
                }
            }
        }

        if (mode == TranslationMode.ONLINE_ONLY && settings.geminiApiKey.isBlank()) {
            return TranslationResult(
                tamilText = "[Add Gemini API key in Settings or switch to Offline/Hybrid]",
                providerTag = "No API Key",
                warning = "Missing Gemini API key"
            )
        }

        val offline = runCatching { mlKitTranslator.translate(englishText) }
            .getOrElse {
                return TranslationResult(
                    tamilText = "[Download Tamil offline pack in Settings]",
                    providerTag = "ML Kit Missing",
                    warning = it.message
                )
            }
        return TranslationResult(tamilText = offline, providerTag = "ML Kit")
    }

    fun close() {
        mlKitTranslator.close()
    }
}
