package com.livetranslate.app.songs

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class SongDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS songs (
                id TEXT PRIMARY KEY,
                song_number TEXT NOT NULL,
                title TEXT NOT NULL,
                english_lyrics TEXT NOT NULL,
                ta_lyrics TEXT NOT NULL,
                ml_lyrics TEXT NOT NULL,
                te_lyrics TEXT NOT NULL,
                kn_lyrics TEXT NOT NULL,
                hi_lyrics TEXT NOT NULL,
                tags TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS songs")
        onCreate(db)
    }

    fun count(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM songs", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun search(query: String): List<SongEntry> {
        val clean = query.trim()
        val sql: String
        val args: Array<String>?
        if (clean.isEmpty()) {
            sql = """
                SELECT id, song_number, title, english_lyrics, ta_lyrics, ml_lyrics, te_lyrics, kn_lyrics, hi_lyrics, tags, updated_at
                FROM songs
                ORDER BY CASE WHEN song_number = '' THEN 1 ELSE 0 END, CAST(song_number AS INTEGER) ASC, title COLLATE NOCASE ASC
            """.trimIndent()
            args = null
        } else {
            val like = "%$clean%"
            sql = """
                SELECT id, song_number, title, english_lyrics, ta_lyrics, ml_lyrics, te_lyrics, kn_lyrics, hi_lyrics, tags, updated_at
                FROM songs
                WHERE title LIKE ? COLLATE NOCASE
                   OR song_number LIKE ? COLLATE NOCASE
                   OR tags LIKE ? COLLATE NOCASE
                   OR english_lyrics LIKE ? COLLATE NOCASE
                   OR ta_lyrics LIKE ? COLLATE NOCASE
                   OR ml_lyrics LIKE ? COLLATE NOCASE
                   OR te_lyrics LIKE ? COLLATE NOCASE
                   OR kn_lyrics LIKE ? COLLATE NOCASE
                   OR hi_lyrics LIKE ? COLLATE NOCASE
                ORDER BY title COLLATE NOCASE ASC
            """.trimIndent()
            args = Array(9) { like }
        }

        val list = mutableListOf<SongEntry>()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                val translations = buildMap {
                    c.getString(4).takeIf { it.isNotBlank() }?.let { put("ta", it) }
                    c.getString(5).takeIf { it.isNotBlank() }?.let { put("ml", it) }
                    c.getString(6).takeIf { it.isNotBlank() }?.let { put("te", it) }
                    c.getString(7).takeIf { it.isNotBlank() }?.let { put("kn", it) }
                    c.getString(8).takeIf { it.isNotBlank() }?.let { put("hi", it) }
                }
                list.add(
                    SongEntry(
                        id = c.getString(0),
                        songNumber = c.getString(1),
                        title = c.getString(2),
                        englishLyrics = c.getString(3),
                        translations = translations,
                        tags = c.getString(9),
                        updatedAt = c.getLong(10)
                    )
                )
            }
        }
        return list
    }

    fun upsertAll(songs: List<SongEntry>) {
        if (songs.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            songs.forEach { song ->
                val cv = ContentValues().apply {
                    put("id", song.id)
                    put("song_number", song.songNumber)
                    put("title", song.title)
                    put("english_lyrics", song.englishLyrics)
                    put("ta_lyrics", song.translations["ta"].orEmpty())
                    put("ml_lyrics", song.translations["ml"].orEmpty())
                    put("te_lyrics", song.translations["te"].orEmpty())
                    put("kn_lyrics", song.translations["kn"].orEmpty())
                    put("hi_lyrics", song.translations["hi"].orEmpty())
                    put("tags", song.tags)
                    put("updated_at", song.updatedAt)
                }
                db.insertWithOnConflict("songs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteById(id: String) {
        writableDatabase.delete("songs", "id = ?", arrayOf(id))
    }

    companion object {
        private const val DB_NAME = "songs.db"
        private const val DB_VERSION = 1
    }
}
