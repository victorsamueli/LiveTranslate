package com.livetranslate.app.songs

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class SongsRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val db = SongDatabaseHelper(context.applicationContext)

    suspend fun ensureSeeded(): Unit = withContext(Dispatchers.IO) {
        if (db.count() == 0) {
            val json = context.assets.open("starter_songs.json")
                .bufferedReader()
                .use { it.readText() }
            val starter = SongJsonParser.parseSongs(json)
            db.upsertAll(starter)
        }
    }

    suspend fun search(query: String): List<SongEntry> = withContext(Dispatchers.IO) {
        db.search(query)
    }

    suspend fun saveSong(song: SongEntry) = withContext(Dispatchers.IO) {
        db.upsertAll(listOf(song))
    }

    suspend fun deleteSong(id: String) = withContext(Dispatchers.IO) {
        db.deleteById(id)
    }

    suspend fun importFromJson(jsonText: String): Int = withContext(Dispatchers.IO) {
        val parsed = SongJsonParser.parseSongs(jsonText)
        db.upsertAll(parsed)
        parsed.size
    }

    suspend fun syncFromUrl(url: String): Int = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Enter a valid http/https JSON URL"
        }
        val request = Request.Builder().url(cleanUrl).build()
        val bodyText = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Sync failed (HTTP ${response.code})")
            }
            response.body?.string() ?: throw IllegalStateException("Empty songbook response")
        }
        val parsed = SongJsonParser.parseSongs(bodyText)
        db.upsertAll(parsed)
        parsed.size
    }
}
