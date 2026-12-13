package com.livetranslate.app.bible

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BibleReferenceDetectorTest {

    @Test
    fun detectsStandardReferencesAndRanges() {
        val text = "Please turn to John 3:16 and also 1 Cor 13:4-7 before we pray."
        val refs = BibleReferenceDetector.findReferences(text)

        assertEquals(2, refs.size)
        assertEquals("John 3:16", refs[0].displayLabel())
        assertEquals("John 3:16", text.substring(refs[0].startIndex, refs[0].endIndex))

        assertEquals("1 Corinthians 13:4-7", refs[1].displayLabel())
        assertEquals("1 Cor 13:4-7", text.substring(refs[1].startIndex, refs[1].endIndex))
    }

    @Test
    fun detectsSpokenAsrNumberWordsAndMapsOriginalIndices() {
        val text = "Let us read John chapter three verse sixteen and Psalm twenty three together."
        val refs = BibleReferenceDetector.findReferences(text)

        assertEquals(2, refs.size)
        assertEquals("John 3:16", refs[0].displayLabel())
        assertEquals(
            "John chapter three verse sixteen",
            text.substring(refs[0].startIndex, refs[0].endIndex)
        )

        assertEquals("Psalms 23", refs[1].displayLabel())
        assertEquals(
            "Psalm twenty three",
            text.substring(refs[1].startIndex, refs[1].endIndex)
        )
    }

    @Test
    fun detectsOrdinalSpokenBookAndSpaceSeparatedChapterVerse() {
        val text = "Look at first Corinthians 13 4 and Romans 8 28."
        val refs = BibleReferenceDetector.findReferences(text)

        assertEquals(2, refs.size)
        assertEquals("1 Corinthians 13:4", refs[0].displayLabel())
        assertEquals("Romans 8:28", refs[1].displayLabel())
    }

    @Test
    fun ignoresCasualNonBibleNumbers() {
        val text = "Please mark 2 items and remind john 3 times before 4 oclock."
        val refs = BibleReferenceDetector.findReferences(text)

        assertTrue(refs.isEmpty())
    }
}
