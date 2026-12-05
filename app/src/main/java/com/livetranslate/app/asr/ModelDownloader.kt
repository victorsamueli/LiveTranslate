package com.livetranslate.app.asr

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AsrModelFiles(
    val encoder: File,
    val decoder: File,
    val joiner: File,
    val tokens: File
)

sealed interface ModelDownloadState {
    data object NotDownloaded : ModelDownloadState
    data class Downloading(val progress: Float, val statusText: String) : ModelDownloadState
    data class Ready(val files: AsrModelFiles) : ModelDownloadState
    data class Error(val message: String) : ModelDownloadState
}

/**
 * Downloads the compact Int8 quantized Sherpa-ONNX Zipformer2 English streaming model (~73 MB total)
 * directly to internal app storage on first run so the APK stays small.
 */
class ModelDownloader(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val modelDir: File
        get() = File(context.filesDir, "models/zipformer2-en-int8")

    private val expectedFiles = listOf(
        ModelFileSpec("encoder-epoch-99-avg-1-chunk-16-left-128.int8.onnx", 71_083_163L),
        ModelFileSpec("decoder-epoch-99-avg-1-chunk-16-left-128.int8.onnx", 1_307_236L),
        ModelFileSpec("joiner-epoch-99-avg-1-chunk-16-left-128.int8.onnx", 259_335L),
        ModelFileSpec("tokens.txt", 5_048L)
    )

    fun getReadyFilesOrNull(): AsrModelFiles? {
        val dir = modelDir
        val files = expectedFiles.map { File(dir, it.name) }
        val allValid = files.zip(expectedFiles).all { (f, spec) ->
            f.exists() && f.length() >= (spec.expectedBytes * 0.9).toLong()
        }
        return if (allValid) {
            AsrModelFiles(
                encoder = files[0],
                decoder = files[1],
                joiner = files[2],
                tokens = files[3]
            )
        } else {
            null
        }
    }

    suspend fun downloadIfNeeded(
        onProgress: (ModelDownloadState) -> Unit
    ): AsrModelFiles = withContext(Dispatchers.IO) {
        getReadyFilesOrNull()?.let { ready ->
            onProgress(ModelDownloadState.Ready(ready))
            return@withContext ready
        }

        val dir = modelDir
        if (!dir.exists()) dir.mkdirs()

        val totalExpectedBytes = expectedFiles.sumOf { it.expectedBytes }
        var downloadedSoFar = 0L

        expectedFiles.forEachIndexed { index, spec ->
            val targetFile = File(dir, spec.name)
            if (targetFile.exists() && targetFile.length() == spec.expectedBytes) {
                downloadedSoFar += spec.expectedBytes
                return@forEachIndexed
            }

            val tempFile = File(dir, "${spec.name}.part")
            val url = "$BASE_URL/${spec.name}"
            onProgress(
                ModelDownloadState.Downloading(
                    progress = (downloadedSoFar.toFloat() / totalExpectedBytes).coerceIn(0f, 1f),
                    statusText = "Downloading English ASR (${index + 1}/${expectedFiles.size}): ${spec.name}"
                )
            )

            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed (${response.code}) for ${spec.name}")
                }
                val body = response.body ?: throw IllegalStateException("Empty body for ${spec.name}")
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesRead: Int
                        var lastReport = 0L
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            downloadedSoFar += bytesRead
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 150L) {
                                lastReport = now
                                val pct = (downloadedSoFar.toFloat() / totalExpectedBytes).coerceIn(0f, 1f)
                                val mbDone = downloadedSoFar / (1024f * 1024f)
                                val mbTotal = totalExpectedBytes / (1024f * 1024f)
                                onProgress(
                                    ModelDownloadState.Downloading(
                                        progress = pct,
                                        statusText = String.format(
                                            "Downloading offline English model: %.1f / %.1f MB",
                                            mbDone,
                                            mbTotal
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                throw IllegalStateException("Failed to finalize ${spec.name}")
            }
        }

        val ready = getReadyFilesOrNull()
            ?: throw IllegalStateException("Downloaded ASR model files failed verification.")
        onProgress(ModelDownloadState.Ready(ready))
        ready
    }

    private data class ModelFileSpec(
        val name: String,
        val expectedBytes: Long
    )

    companion object {
        private const val BASE_URL =
            "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-2023-06-26/resolve/main"
    }
}
