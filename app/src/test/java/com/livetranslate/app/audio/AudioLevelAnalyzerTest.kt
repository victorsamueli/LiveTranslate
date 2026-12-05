package com.livetranslate.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioLevelAnalyzerTest {

    @Test
    fun silentBufferProducesZeroLevelAndNoClipping() {
        val silence = ShortArray(1600) { 0 }
        val metrics = AudioLevelAnalyzer.analyze(silence, silence.size)
        assertEquals(0f, metrics.rmsNormalized, 0.001f)
        assertFalse(metrics.isClipping)
    }

    @Test
    fun peakSamplesTriggerClippingFlag() {
        val loud = ShortArray(1600) { 32700 }
        val metrics = AudioLevelAnalyzer.analyze(loud, loud.size)
        assertTrue(metrics.isClipping)
        assertTrue(metrics.rmsNormalized > 0.95f)
    }
}
