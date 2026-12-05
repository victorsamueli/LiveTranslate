package com.livetranslate.app.translate

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

/**
 * Offline English -> Tamil neural machine translation powered by Google ML Kit (~30 MB model).
 */
class MlKitTranslator {

    private val options = TranslatorOptions.Builder()
        .setSourceLanguage(TranslateLanguage.ENGLISH)
        .setTargetLanguage(TranslateLanguage.TAMIL)
        .build()

    private val translator: Translator = Translation.getClient(options)
    private val modelManager = RemoteModelManager.getInstance()

    suspend fun isModelDownloaded(): Boolean {
        val tamilModel = TranslateRemoteModel.Builder(TranslateLanguage.TAMIL).build()
        return runCatching {
            modelManager.isModelDownloaded(tamilModel).await()
        }.getOrDefault(false)
    }

    suspend fun ensureModelDownloaded() {
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions).await()
    }

    suspend fun translate(englishText: String): String {
        val clean = englishText.trim()
        if (clean.isEmpty()) return ""
        return translator.translate(clean).await().trim()
    }

    fun close() {
        translator.close()
    }
}
