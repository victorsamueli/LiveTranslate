package com.livetranslate.app.translate

/**
 * Stabilizes streaming ASR partials by tracking committed sentences vs. the live draft tail,
 * and rate-limits draft re-translations to keep teleprompter Tamil text steady and readable.
 */
class TranscriptStabilizer(
    private val draftIntervalMs: Long = 650L
) {
    private var lastDraftTranslated: String = ""
    private var lastDraftTranslateAtMs: Long = 0L

    data class UpdateDecision(
        val commitEnglish: String? = null,
        val liveDraftEnglish: String = "",
        val shouldTranslateDraft: Boolean = false
    )

    fun onAsrUpdate(
        recognizedText: String,
        isEndpoint: Boolean,
        nowMs: Long
    ): UpdateDecision {
        val clean = recognizedText.trim()
        if (clean.isEmpty()) {
            return UpdateDecision()
        }

        if (isEndpoint) {
            lastDraftTranslated = ""
            lastDraftTranslateAtMs = 0L
            return UpdateDecision(
                commitEnglish = clean,
                liveDraftEnglish = "",
                shouldTranslateDraft = false
            )
        }

        val changed = clean != lastDraftTranslated
        val elapsedOk = (nowMs - lastDraftTranslateAtMs) >= draftIntervalMs
        val shouldTranslate = changed && elapsedOk && clean.length >= 3

        if (shouldTranslate) {
            lastDraftTranslated = clean
            lastDraftTranslateAtMs = nowMs
        }

        return UpdateDecision(
            commitEnglish = null,
            liveDraftEnglish = clean,
            shouldTranslateDraft = shouldTranslate
        )
    }

    fun reset() {
        lastDraftTranslated = ""
        lastDraftTranslateAtMs = 0L
    }
}
