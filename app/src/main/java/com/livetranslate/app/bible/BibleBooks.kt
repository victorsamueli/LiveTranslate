package com.livetranslate.app.bible

data class BibleBook(
    val index: Int, // 1..66 canonical order
    val canonicalName: String,
    val chapterCount: Int,
    val aliases: List<String>
)

object BibleBooks {
    val ALL: List<BibleBook> = listOf(
        BibleBook(1, "Genesis", 50, listOf("genesis", "gen")),
        BibleBook(2, "Exodus", 40, listOf("exodus", "exod", "ex")),
        BibleBook(3, "Leviticus", 27, listOf("leviticus", "lev")),
        BibleBook(4, "Numbers", 36, listOf("numbers", "num")),
        BibleBook(5, "Deuteronomy", 34, listOf("deuteronomy", "deut", "dt")),
        BibleBook(6, "Joshua", 24, listOf("joshua", "josh")),
        BibleBook(7, "Judges", 21, listOf("judges", "judg")),
        BibleBook(8, "Ruth", 4, listOf("ruth")),
        BibleBook(9, "1 Samuel", 31, listOf("1 samuel", "1st samuel", "first samuel", "1 sam", "1sam")),
        BibleBook(10, "2 Samuel", 24, listOf("2 samuel", "2nd samuel", "second samuel", "2 sam", "2sam")),
        BibleBook(11, "1 Kings", 22, listOf("1 kings", "1st kings", "first kings", "1 kgs", "1kgs")),
        BibleBook(12, "2 Kings", 25, listOf("2 kings", "2nd kings", "second kings", "2 kgs", "2kgs")),
        BibleBook(13, "1 Chronicles", 29, listOf("1 chronicles", "1st chronicles", "first chronicles", "1 chron", "1 chr")),
        BibleBook(14, "2 Chronicles", 36, listOf("2 chronicles", "2nd chronicles", "second chronicles", "2 chron", "2 chr")),
        BibleBook(15, "Ezra", 10, listOf("ezra")),
        BibleBook(16, "Nehemiah", 13, listOf("nehemiah", "neh")),
        BibleBook(17, "Esther", 10, listOf("esther", "esth")),
        BibleBook(18, "Job", 42, listOf("job")),
        BibleBook(19, "Psalms", 150, listOf("psalms", "psalm", "ps", "psa")),
        BibleBook(20, "Proverbs", 31, listOf("proverbs", "proverb", "prov", "pr")),
        BibleBook(21, "Ecclesiastes", 12, listOf("ecclesiastes", "eccl", "ecc")),
        BibleBook(22, "Song of Solomon", 8, listOf("song of solomon", "song of songs", "canticles")),
        BibleBook(23, "Isaiah", 66, listOf("isaiah", "isa")),
        BibleBook(24, "Jeremiah", 52, listOf("jeremiah", "jer")),
        BibleBook(25, "Lamentations", 5, listOf("lamentations", "lam")),
        BibleBook(26, "Ezekiel", 48, listOf("ezekiel", "ezek")),
        BibleBook(27, "Daniel", 12, listOf("daniel", "dan")),
        BibleBook(28, "Hosea", 14, listOf("hosea", "hos")),
        BibleBook(29, "Joel", 3, listOf("joel")),
        BibleBook(30, "Amos", 9, listOf("amos")),
        BibleBook(31, "Obadiah", 1, listOf("obadiah", "obad")),
        BibleBook(32, "Jonah", 4, listOf("jonah")),
        BibleBook(33, "Micah", 7, listOf("micah", "mic")),
        BibleBook(34, "Nahum", 3, listOf("nahum", "nah")),
        BibleBook(35, "Habakkuk", 3, listOf("habakkuk", "hab")),
        BibleBook(36, "Zephaniah", 3, listOf("zephaniah", "zeph")),
        BibleBook(37, "Haggai", 2, listOf("haggai", "hag")),
        BibleBook(38, "Zechariah", 14, listOf("zechariah", "zech")),
        BibleBook(39, "Malachi", 4, listOf("malachi", "mal")),
        BibleBook(40, "Matthew", 28, listOf("matthew", "matt", "mt")),
        BibleBook(41, "Mark", 16, listOf("mark", "mk")),
        BibleBook(42, "Luke", 24, listOf("luke", "lk")),
        BibleBook(43, "John", 21, listOf("john", "jn")),
        BibleBook(44, "Acts", 28, listOf("acts", "acts of the apostles")),
        BibleBook(45, "Romans", 16, listOf("romans", "rom")),
        BibleBook(46, "1 Corinthians", 16, listOf("1 corinthians", "1st corinthians", "first corinthians", "1 cor", "1cor")),
        BibleBook(47, "2 Corinthians", 13, listOf("2 corinthians", "2nd corinthians", "second corinthians", "2 cor", "2cor")),
        BibleBook(48, "Galatians", 6, listOf("galatians", "gal")),
        BibleBook(49, "Ephesians", 6, listOf("ephesians", "eph")),
        BibleBook(50, "Philippians", 4, listOf("philippians", "phil", "php")),
        BibleBook(51, "Colossians", 4, listOf("colossians", "col")),
        BibleBook(52, "1 Thessalonians", 5, listOf("1 thessalonians", "1st thessalonians", "first thessalonians", "1 thess", "1thess")),
        BibleBook(53, "2 Thessalonians", 3, listOf("2 thessalonians", "2nd thessalonians", "second thessalonians", "2 thess", "2thess")),
        BibleBook(54, "1 Timothy", 6, listOf("1 timothy", "1st timothy", "first timothy", "1 tim", "1tim")),
        BibleBook(55, "2 Timothy", 4, listOf("2 timothy", "2nd timothy", "second timothy", "2 tim", "2tim")),
        BibleBook(56, "Titus", 3, listOf("titus")),
        BibleBook(57, "Philemon", 1, listOf("philemon", "philem")),
        BibleBook(58, "Hebrews", 13, listOf("hebrews", "heb")),
        BibleBook(59, "James", 5, listOf("james", "jas")),
        BibleBook(60, "1 Peter", 5, listOf("1 peter", "1st peter", "first peter", "1 pet", "1pet")),
        BibleBook(61, "2 Peter", 3, listOf("2 peter", "2nd peter", "second peter", "2 pet", "2pet")),
        BibleBook(62, "1 John", 5, listOf("1 john", "1st john", "first john", "1 jn", "1jn")),
        BibleBook(63, "2 John", 1, listOf("2 john", "2nd john", "second john", "2 jn", "2jn")),
        BibleBook(64, "3 John", 1, listOf("3 john", "3rd john", "third john", "3 jn", "3jn")),
        BibleBook(65, "Jude", 1, listOf("jude")),
        BibleBook(66, "Revelation", 22, listOf("revelation", "revelations", "rev"))
    )

    // Longest alias first so "1 John" matches before "John" and "Song of Solomon" before anything shorter.
    val ALIAS_TO_BOOK: List<Pair<String, BibleBook>> = ALL
        .flatMap { book -> book.aliases.map { alias -> alias to book } }
        .sortedByDescending { it.first.length }

    fun byIndex(index: Int): BibleBook? = ALL.firstOrNull { it.index == index }
}
