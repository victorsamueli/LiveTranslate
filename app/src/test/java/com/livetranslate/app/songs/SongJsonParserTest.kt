package com.livetranslate.app.songs

import com.livetranslate.app.translate.TargetLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongJsonParserTest {

    @Test
    fun parsesMultiLanguageSongJsonAndSupportsSearch() {
        val json = """
            [
              {
                "id": "grace-1",
                "songNumber": "12",
                "title": "Amazing Grace",
                "tags": "worship, grace",
                "englishLyrics": "Amazing grace how sweet the sound",
                "translations": {
                  "ta": "அதிசய கிருபை",
                  "ml": "അതിശയ കൃപ",
                  "hi": "अद्भुत अनुग्रह"
                }
              }
            ]
        """.trimIndent()

        val songs = SongJsonParser.parseSongs(json)
        assertEquals(1, songs.size)
        val song = songs.first()
        assertEquals("12", song.songNumber)
        assertEquals("அதிசய கிருபை", song.lyricsFor(TargetLanguage.TAMIL))
        assertEquals("അതിശയ കൃപ", song.lyricsFor(TargetLanguage.MALAYALAM))

        assertTrue(SongJsonParser.matchesQuery(song, "12"))
        assertTrue(SongJsonParser.matchesQuery(song, "அதிசய"))
        assertTrue(SongJsonParser.matchesQuery(song, "worship"))
        assertFalse(SongJsonParser.matchesQuery(song, "nonexistent"))
    }
}
