package com.livetranslate.app.songs

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Pure Kotlin parser/serializer for multi-language pre-translated song JSON arrays.
 */
object SongJsonParser {

    fun parseSongs(jsonText: String): List<SongEntry> {
        val clean = jsonText.trimStart('\uFEFF').trim()
        if (clean.isEmpty()) return emptyList()

        val array = if (clean.startsWith("{")) {
            JSONObject(clean).getJSONArray("songs")
        } else {
            JSONArray(clean)
        }

        val list = ArrayList<SongEntry>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue

            val id = obj.optString("id").trim().ifEmpty {
                title.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "-")
                    .trim('-')
                    .ifEmpty { UUID.randomUUID().toString() }
            }

            val translationsObj = obj.optJSONObject("translations")
            val translations = buildMap<String, String> {
                if (translationsObj != null) {
                    val keys = translationsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next().lowercase()
                        val v = translationsObj.optString(k).trim()
                        if (v.isNotEmpty()) put(k, v)
                    }
                }
                // Also support flat fields like "ta", "ml", "te", "kn", "hi" if present
                listOf("ta", "ml", "te", "kn", "hi").forEach { code ->
                    val flat = obj.optString(code).trim()
                    if (flat.isNotEmpty() && !containsKey(code)) {
                        put(code, flat)
                    }
                }
            }

            list.add(
                SongEntry(
                    id = id,
                    songNumber = obj.optString("songNumber").trim(),
                    title = title,
                    englishLyrics = obj.optString("englishLyrics").trim(),
                    translations = translations,
                    tags = obj.optString("tags").trim()
                )
            )
        }
        return list
    }

    fun matchesQuery(song: SongEntry, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        if (song.title.lowercase().contains(q)) return true
        if (song.songNumber.lowercase().contains(q)) return true
        if (song.tags.lowercase().contains(q)) return true
        if (song.englishLyrics.lowercase().contains(q)) return true
        return song.translations.values.any { it.lowercase().contains(q) }
    }
}
