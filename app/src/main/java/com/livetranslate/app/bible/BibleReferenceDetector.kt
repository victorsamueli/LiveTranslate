package com.livetranslate.app.bible

data class BibleReference(
    val book: BibleBook,
    val chapter: Int,
    val startVerse: Int?,
    val endVerse: Int?,
    val matchedText: String,
    val startIndex: Int, // inclusive in original English string
    val endIndex: Int    // exclusive in original English string
) {
    fun displayLabel(): String {
        return when {
            startVerse == null -> "${book.canonicalName} $chapter"
            endVerse != null && endVerse > startVerse ->
                "${book.canonicalName} $chapter:$startVerse-$endVerse"
            else -> "${book.canonicalName} $chapter:$startVerse"
        }
    }
}

/**
 * Detects both standard ("John 3:16", "1 Cor 13:4-7") and spoken ASR Bible references
 * ("john chapter three verse sixteen", "first corinthians 13 4", "psalm twenty three")
 * while preserving exact character ranges in the original English text for highlighting.
 */
object BibleReferenceDetector {

    private val bookAlternation = BibleBooks.ALIAS_TO_BOOK
        .joinToString("|") { Regex.escape(it.first).replace("\\ ", "\\s+") }

    private val aliasLookup: Map<String, BibleBook> = BibleBooks.ALIAS_TO_BOOK
        .associate { (alias, book) -> alias.lowercase() to book }

    private val referenceRegex = Regex(
        pattern = """\b($bookAlternation)\b\.?\s+(?:(chapter|ch\.?)\s+)?(\d{1,3})(?:\s*(?::|\.|,|verses?\s+|verse\s+|v\.?\s+|\s+)\s*(\d{1,3})(?:\s*(?:-|–|—|to|through)\s*(\d{1,3}))?)?""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    private val ones = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14,
        "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18,
        "nineteen" to 19
    )

    private val tens = mapOf(
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90
    )

    private val units1to9 = mapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
        "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9
    )

    private data class NormPiece(
        val text: String,
        val origStart: Int,
        val origEnd: Int
    )

    fun findReferences(text: String): List<BibleReference> {
        if (text.isBlank()) return emptyList()

        // Normalize spoken number words into digits while keeping exact mapping back to original indices.
        val (normalized, indexMap) = normalizeSpokenNumbersWithMap(text)
        val results = mutableListOf<BibleReference>()

        for (match in referenceRegex.findAll(normalized)) {
            val rawBook = match.groupValues[1]
                .lowercase()
                .replace(Regex("\\s+"), " ")
                .trim()
            val book = aliasLookup[rawBook] ?: continue

            val hasChapterWord = match.groupValues[2].isNotBlank()
            val chapter = match.groupValues[3].toIntOrNull() ?: continue
            if (chapter !in 1..book.chapterCount) continue

            val verseStr = match.groupValues[4]
            val endVerseStr = match.groupValues[5]
            val startVerse = verseStr.toIntOrNull()
            val endVerse = endVerseStr.toIntOrNull()

            // Avoid false positives like "mark 2" or "john 3" unless it has a verse, "chapter", or is Psalm(s).
            val isPsalm = book.index == 19
            if (startVerse == null && !hasChapterWord && !isPsalm) {
                continue
            }
            if (startVerse != null && startVerse !in 1..176) continue
            if (endVerse != null && (startVerse == null || endVerse < startVerse || endVerse > 176)) {
                continue
            }

            val trimmedMatch = match.value.trimEnd()
            val normStart = match.range.first
            val normEndExclusive = normStart + trimmedMatch.length
            if (normStart >= indexMap.size || normEndExclusive <= normStart) continue

            val origStart = indexMap[normStart].first
            val origEnd = indexMap[normEndExclusive - 1].second
            if (origStart < 0 || origEnd > text.length || origEnd <= origStart) continue

            if (results.any { origStart < it.endIndex && origEnd > it.startIndex }) {
                continue
            }

            results.add(
                BibleReference(
                    book = book,
                    chapter = chapter,
                    startVerse = startVerse,
                    endVerse = endVerse,
                    matchedText = text.substring(origStart, origEnd),
                    startIndex = origStart,
                    endIndex = origEnd
                )
            )
        }
        return results
    }

    /**
     * Converts spoken numbers (e.g. "three", "twenty three", "one hundred nineteen") into digit strings
     * while preserving a character-level (origStart, origEnd) lookup table for the normalized string.
     */
    private fun normalizeSpokenNumbersWithMap(text: String): Pair<String, List<Pair<Int, Int>>> {
        val wordOrGapRegex = Regex("""[A-Za-z]+|\d+|[^A-Za-z0-9]+""")
        val rawTokens = wordOrGapRegex.findAll(text).map {
            NormPiece(it.value, it.range.first, it.range.last + 1)
        }.toList()

        val pieces = mutableListOf<NormPiece>()
        var i = 0
        while (i < rawTokens.size) {
            val tok = rawTokens[i]
            val lower = tok.text.lowercase()

            // Do not convert "one" before "samuel"/"kings"/"chronicles"/"corinthians"/"thessalonians"/"timothy"/"peter"/"john"
            // if spoken as "first..." (that's "first", not "one"); "one" can start "one hundred ...".
            if (lower == "one" && i + 2 < rawTokens.size &&
                rawTokens[i + 1].text.isBlank() &&
                rawTokens[i + 2].text.equals("hundred", ignoreCase = true)
            ) {
                var value = 100
                var lastIdx = i + 2
                var cursor = i + 3
                if (cursor + 1 < rawTokens.size &&
                    rawTokens[cursor].text.isBlank() &&
                    rawTokens[cursor + 1].text.equals("and", ignoreCase = true)
                ) {
                    cursor += 2
                }
                if (cursor + 1 < rawTokens.size && rawTokens[cursor].text.isBlank()) {
                    val tailLower = rawTokens[cursor + 1].text.lowercase()
                    val tailTens = tens[tailLower]
                    val tailOnes = ones[tailLower]
                    if (tailTens != null) {
                        value += tailTens
                        lastIdx = cursor + 1
                        if (cursor + 3 < rawTokens.size &&
                            rawTokens[cursor + 2].text.isBlank()
                        ) {
                            val u = units1to9[rawTokens[cursor + 3].text.lowercase()]
                            if (u != null) {
                                value += u
                                lastIdx = cursor + 3
                            }
                        }
                    } else if (tailOnes != null) {
                        value += tailOnes
                        lastIdx = cursor + 1
                    }
                }
                pieces.add(NormPiece(value.toString(), tok.origStart, rawTokens[lastIdx].origEnd))
                i = lastIdx + 1
                continue
            }

            val tensVal = tens[lower]
            if (tensVal != null) {
                var value = tensVal
                var lastIdx = i
                if (i + 2 < rawTokens.size &&
                    (rawTokens[i + 1].text.isBlank() || rawTokens[i + 1].text == "-")
                ) {
                    val unitVal = units1to9[rawTokens[i + 2].text.lowercase()]
                    if (unitVal != null) {
                        value += unitVal
                        lastIdx = i + 2
                    }
                }
                pieces.add(NormPiece(value.toString(), tok.origStart, rawTokens[lastIdx].origEnd))
                i = lastIdx + 1
                continue
            }

            val oneVal = ones[lower]
            if (oneVal != null) {
                pieces.add(NormPiece(oneVal.toString(), tok.origStart, tok.origEnd))
                i++
                continue
            }

            pieces.add(tok)
            i++
        }

        val sb = StringBuilder()
        val charMap = ArrayList<Pair<Int, Int>>(text.length)
        for (p in pieces) {
            for (ch in p.text) {
                sb.append(ch)
                charMap.add(p.origStart to p.origEnd)
            }
        }
        return sb.toString() to charMap
    }
}
