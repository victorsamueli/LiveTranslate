package com.livetranslate.app.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/**
 * Offline English -> TargetLanguage neural machine translation powered by Google ML Kit (~30 MB per language).
 * Supports Tamil, Telugu, Kannada, and Hindi offline; Malayalam falls back to Gemini online.
 */
class MlKitTranslator {

    private val clients = ConcurrentHashMap<TargetLanguage, Translator>()
    private val modelManager = RemoteModelManager.getInstance()

    private fun clientFor(language: TargetLanguage): Translator {
        val code = language.mlKitCode
            ?: throw IllegalStateException("${language.englishName} is not supported by offline ML Kit.")
        return clients.getOrPut(language) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(code)
                .build()
            Translation.getClient(options)
        }
    }

    suspend fun isModelDownloaded(language: TargetLanguage): Boolean {
        val code = language.mlKitCode ?: return false
        val model = TranslateRemoteModel.Builder(code).build()
        return runCatching {
            modelManager.isModelDownloaded(model).await()
        }.getOrDefault(false)
    }

    suspend fun ensureModelDownloaded(language: TargetLanguage) {
        if (!language.supportsOfflineMlKit) return
        val conditions = DownloadConditions.Builder().build()
        clientFor(language).downloadModelIfNeeded(conditions).await()
    }

    suspend fun translate(englishText: String, language: TargetLanguage): String {
        val clean = englishText.trim()
        if (clean.isEmpty()) return ""
        return clientFor(language).translate(clean).await().trim()
    }

    fun close() {
        clients.values.forEach { runCatching { it.close() } }
        clients.clear()
    }
}
