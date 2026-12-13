package com.livetranslate.app.bible

import android.content.Context
import com.livetranslate.app.translate.HybridTranslationEngine
import com.livetranslate.app.translate.TargetLanguage
import com.livetranslate.app.translate.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BibleLookupResult(
    val reference: BibleReference,
    val targetLanguage: TargetLanguage,
    val localizedBookTitle: String,
    val targetVerses: List<BibleVerseRow>,
    val englishVerses: List<BibleVerseRow>,
    val sourceLabel: String,
    val isOfflinePackMissing: Boolean
)

/**
 * Provides fast offline SQLite Bible lookups per language pack (~10 MB JSON indexed into SQLite)
 * with graceful online fallback (bible-api.com English WEB + translation) when a pack isn't downloaded yet.
 */
class BibleRepository(
    context: Context,
    private val translationEngine: HybridTranslationEngine,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private val db = BibleDatabaseHelper(context.applicationContext)

    fun installedLanguageCodes(): Set<String> = db.installedLanguages()

    fun isLanguageInstalled(language: TargetLanguage): Boolean =
        db.isLanguageInstalled(language.code)

    fun isEnglishInstalled(): Boolean = db.isLanguageInstalled(EN_CODE)

    suspend fun downloadLanguagePack(
        langCode: String,
        jsonFilename: String,
        onStatus: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        onStatus("Downloading $langCode Bible pack...")
        val url = "$BASE_BIBLE_URL/$jsonFilename"
        val request = Request.Builder().url(url).build()

        val jsonText = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Bible pack download failed (HTTP ${response.code})")
            }
            val bytes = response.body?.bytes()
                ?: throw IllegalStateException("Empty Bible pack response")
            bytes.toString(Charsets.UTF_8).trimStart('\uFEFF')
        }

        onStatus("Indexing $langCode verses locally...")
        val booksArray = JSONArray(jsonText)
        val bookNames = ArrayList<String>(booksArray.length())
        val booksChapters = ArrayList<List<List<String>>>(booksArray.length())

        for (b in 0 until booksArray.length()) {
            val bookObj = booksArray.getJSONObject(b)
            bookNames.add(bookObj.optString("name"))
            val chArray = bookObj.getJSONArray("chapters")
            val chapters = ArrayList<List<String>>(chArray.length())
            for (c in 0 until chArray.length()) {
                val vArray = chArray.getJSONArray(c)
                val verses = ArrayList<String>(vArray.length())
                for (v in 0 until vArray.length()) {
                    verses.add(vArray.optString(v))
                }
                chapters.add(verses)
            }
            booksChapters.add(chapters)
        }

        db.replaceLanguagePack(
            langCode = langCode,
            localizedBookNames = bookNames,
            booksChapters = booksChapters
        )
    }

    suspend fun lookupReference(
        reference: BibleReference,
        settings: UserSettings
    ): BibleLookupResult = withContext(Dispatchers.IO) {
        val lang = settings.targetLanguage
        val targetInstalled = db.isLanguageInstalled(lang.code)
        val enInstalled = db.isLanguageInstalled(EN_CODE)

        var targetVerses = if (targetInstalled) {
            db.queryVerses(
                langCode = lang.code,
                bookIndex = reference.book.index,
                chapter = reference.chapter,
                startVerse = reference.startVerse,
                endVerse = reference.endVerse
            )
        } else {
            emptyList()
        }

        var englishVerses = if (enInstalled) {
            db.queryVerses(
                langCode = EN_CODE,
                bookIndex = reference.book.index,
                chapter = reference.chapter,
                startVerse = reference.startVerse,
                endVerse = reference.endVerse
            )
        } else {
            emptyList()
        }

        val localizedBook = db.getLocalizedBookName(lang.code, reference.book.index)
            ?.takeIf { it.isNotBlank() }
            ?: reference.book.canonicalName

        if (targetVerses.isNotEmpty()) {
            return@withContext BibleLookupResult(
                reference = reference,
                targetLanguage = lang,
                localizedBookTitle = localizedBook,
                targetVerses = targetVerses,
                englishVerses = englishVerses,
                sourceLabel = "${lang.bibleVersionLabel} (Offline)",
                isOfflinePackMissing = false
            )
        }

        // Fallback if offline Bible pack isn't downloaded yet: fetch English online and translate it.
        if (englishVerses.isEmpty()) {
            englishVerses = fetchOnlineEnglishVerses(reference)
        }

        if (englishVerses.isNotEmpty()) {
            val translatedRows = englishVerses.map { row ->
                val translated = translationEngine.translateFinal(
                    englishText = row.text,
                    settings = settings,
                    previousContext = ""
                ).translatedText
                BibleVerseRow(verseNumber = row.verseNumber, text = translated)
            }
            return@withContext BibleLookupResult(
                reference = reference,
                targetLanguage = lang,
                localizedBookTitle = reference.book.canonicalName,
                targetVerses = translatedRows,
                englishVerses = englishVerses,
                sourceLabel = "Translated Fallback (Download ${lang.englishName} Bible for exact text)",
                isOfflinePackMissing = true
            )
        }

        BibleLookupResult(
            reference = reference,
            targetLanguage = lang,
            localizedBookTitle = localizedBook,
            targetVerses = emptyList(),
            englishVerses = emptyList(),
            sourceLabel = "Offline ${lang.englishName} Bible pack not installed",
            isOfflinePackMissing = true
        )
    }

    private fun fetchOnlineEnglishVerses(reference: BibleReference): List<BibleVerseRow> {
        val query = reference.displayLabel().replace(" ", "%20")
        val url = "https://bible-api.com/$query?translation=web"
        return runCatching {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val arr = root.optJSONArray("verses") ?: return emptyList()
                List(arr.length()) { idx ->
                    val obj = arr.getJSONObject(idx)
                    BibleVerseRow(
                        verseNumber = obj.optInt("verse", idx + 1),
                        text = obj.optString("text").trim()
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        const val EN_CODE = "en"
        const val EN_JSON_FILE = "en_web.json"
        private const val BASE_BIBLE_URL =
            "https://raw.githubusercontent.com/thiagobodruk/bible/master/json"
    }
}
