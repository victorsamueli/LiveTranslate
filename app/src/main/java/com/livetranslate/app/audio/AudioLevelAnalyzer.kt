package com.livetranslate.app.audio

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

data class AudioLevelMetrics(
    val rmsNormalized: Float,
    val dbFs: Float,
    val isClipping: Boolean
)

/**
 * Computes normalized RMS loudness, decibels full-scale (dBFS), and peak clipping
 * from 16-bit PCM buffers so interpreters can dial in USB-C line-in gain cleanly.
 */
object AudioLevelAnalyzer {
    private const val MIN_DB = -60f
    private const val CLIP_THRESHOLD = 32400

    fun analyze(samples: ShortArray, count: Int): AudioLevelMetrics {
        if (count <= 0) {
            return AudioLevelMetrics(0f, MIN_DB, false)
        }

        var sumSquares = 0.0
        var peak = 0
        for (i in 0 until count) {
            val s = samples[i].toInt()
            val absVal = abs(s)
            if (absVal > peak) peak = absVal
            sumSquares += s.toDouble() * s.toDouble()
        }

        val rms = sqrt(sumSquares / count) / 32768.0
        val db = if (rms > 1e-6) {
            (20.0 * log10(rms)).toFloat().coerceIn(MIN_DB, 0f)
        } else {
            MIN_DB
        }
        val normalized = ((db - MIN_DB) / -MIN_DB).coerceIn(0f, 1f)
        return AudioLevelMetrics(
            rmsNormalized = normalized,
            dbFs = db,
            isClipping = peak >= CLIP_THRESHOLD
        )
    }
}
