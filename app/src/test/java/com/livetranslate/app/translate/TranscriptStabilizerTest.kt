package com.livetranslate.app.translate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptStabilizerTest {

    @Test
    fun debouncesDraftTranslationsWithinInterval() {
        val stabilizer = TranscriptStabilizer(draftIntervalMs = 600L)

        val first = stabilizer.onAsrUpdate("Welcome everyone", isEndpoint = false, nowMs = 1000L)
        assertTrue(first.shouldTranslateDraft)
        assertEquals("Welcome everyone", first.liveDraftEnglish)
        assertNull(first.commitEnglish)

        val tooSoon = stabilizer.onAsrUpdate("Welcome everyone today", isEndpoint = false, nowMs = 1300L)
        assertFalse(tooSoon.shouldTranslateDraft)

        val afterInterval = stabilizer.onAsrUpdate("Welcome everyone today", isEndpoint = false, nowMs = 1700L)
        assertTrue(afterInterval.shouldTranslateDraft)
    }

    @Test
    fun endpointCommitsSentenceAndResetsDraftState() {
        val stabilizer = TranscriptStabilizer(draftIntervalMs = 600L)

        stabilizer.onAsrUpdate("Good morning", isEndpoint = false, nowMs = 1000L)
        val committed = stabilizer.onAsrUpdate("Good morning friends", isEndpoint = true, nowMs = 1200L)

        assertEquals("Good morning friends", committed.commitEnglish)
        assertEquals("", committed.liveDraftEnglish)
        assertFalse(committed.shouldTranslateDraft)
    }
}
