package com.livetranslate.app.bible

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

data class BibleVerseRow(
    val verseNumber: Int,
    val text: String
)

class BibleDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS bible_verses (
                lang_code TEXT NOT NULL,
                book_index INTEGER NOT NULL,
                chapter INTEGER NOT NULL,
                verse INTEGER NOT NULL,
                text TEXT NOT NULL,
                PRIMARY KEY (lang_code, book_index, chapter, verse)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS bible_packs (
                lang_code TEXT PRIMARY KEY,
                book_name_json TEXT NOT NULL,
                verse_count INTEGER NOT NULL,
                installed_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS bible_verses")
        db.execSQL("DROP TABLE IF EXISTS bible_packs")
        onCreate(db)
    }

    fun isLanguageInstalled(langCode: String): Boolean {
        val db = readableDatabase
        db.rawQuery(
            "SELECT verse_count FROM bible_packs WHERE lang_code = ?",
            arrayOf(langCode)
        ).use { c ->
            return c.moveToFirst() && c.getInt(0) > 0
        }
    }

    fun installedLanguages(): Set<String> {
        val result = mutableSetOf<String>()
        readableDatabase.rawQuery(
            "SELECT lang_code FROM bible_packs WHERE verse_count > 0",
            null
        ).use { c ->
            while (c.moveToNext()) {
                result.add(c.getString(0))
            }
        }
        return result
    }

    fun getLocalizedBookName(langCode: String, bookIndex: Int): String? {
        readableDatabase.rawQuery(
            "SELECT book_name_json FROM bible_packs WHERE lang_code = ?",
            arrayOf(langCode)
        ).use { c ->
            if (!c.moveToFirst()) return null
            val arr = runCatching { JSONArray(c.getString(0)) }.getOrNull() ?: return null
            val idx = bookIndex - 1
            return if (idx in 0 until arr.length()) arr.optString(idx) else null
        }
    }

    fun replaceLanguagePack(
        langCode: String,
        localizedBookNames: List<String>,
        booksChapters: List<List<List<String>>>
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("bible_verses", "lang_code = ?", arrayOf(langCode))
            db.delete("bible_packs", "lang_code = ?", arrayOf(langCode))

            val insertStmt = db.compileStatement(
                "INSERT INTO bible_verses (lang_code, book_index, chapter, verse, text) VALUES (?, ?, ?, ?, ?)"
            )
            var totalVerses = 0
            booksChapters.forEachIndexed { bookIdxZero, chapters ->
                val bookIndex = bookIdxZero + 1
                chapters.forEachIndexed { chIdxZero, verses ->
                    val chapter = chIdxZero + 1
                    verses.forEachIndexed { vIdxZero, verseText ->
                        insertStmt.clearBindings()
                        insertStmt.bindString(1, langCode)
                        insertStmt.bindLong(2, bookIndex.toLong())
                        insertStmt.bindLong(3, chapter.toLong())
                        insertStmt.bindLong(4, (vIdxZero + 1).toLong())
                        insertStmt.bindString(5, verseText.trim())
                        insertStmt.executeInsert()
                        totalVerses++
                    }
                }
            }

            val packValues = ContentValues().apply {
                put("lang_code", langCode)
                put("book_name_json", JSONArray(localizedBookNames).toString())
                put("verse_count", totalVerses)
                put("installed_at", System.currentTimeMillis())
            }
            db.insert("bible_packs", null, packValues)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun queryVerses(
        langCode: String,
        bookIndex: Int,
        chapter: Int,
        startVerse: Int?,
        endVerse: Int?
    ): List<BibleVerseRow> {
        val db = readableDatabase
        val args: Array<String>
        val sql = if (startVerse != null) {
            val endV = endVerse ?: startVerse
            args = arrayOf(
                langCode,
                bookIndex.toString(),
                chapter.toString(),
                startVerse.toString(),
                endV.toString()
            )
            """
            SELECT verse, text FROM bible_verses
            WHERE lang_code = ? AND book_index = ? AND chapter = ? AND verse BETWEEN ? AND ?
            ORDER BY verse ASC
            """.trimIndent()
        } else {
            // Whole chapter reference (e.g., "Psalm 23") -> return first 15 verses quickly
            args = arrayOf(langCode, bookIndex.toString(), chapter.toString())
            """
            SELECT verse, text FROM bible_verses
            WHERE lang_code = ? AND book_index = ? AND chapter = ?
            ORDER BY verse ASC
            LIMIT 25
            """.trimIndent()
        }

        val list = mutableListOf<BibleVerseRow>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                list.add(BibleVerseRow(verseNumber = c.getInt(0), text = c.getString(1)))
            }
        }
        return list
    }

    companion object {
        private const val DB_NAME = "bible.db"
        private const val DB_VERSION = 1
    }
}
