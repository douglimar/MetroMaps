package br.com.ddmsoftware.metromaps.domain.usecase

import java.text.Normalizer

/** Text normalisation shared by the search index and the queries run against it. */
object SearchText {
    private val marks = Regex("\\p{Mn}+")
    private val separators = Regex("[\\p{Punct}\\s]+")

    /** Lower case, accents removed, punctuation collapsed to single spaces. */
    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFKD)
            .replace(marks, "")
            .lowercase()
            .replace(separators, " ")
            .trim()

    /** True for scripts written without spaces (CJK, Thai), where token search fails. */
    fun needsSubstringSearch(text: String): Boolean = text.any {
        val block = Character.UnicodeBlock.of(it)
        block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.HANGUL_SYLLABLES ||
            block == Character.UnicodeBlock.THAI
    }

    /** FTS4 MATCH expression: every word must match as a prefix. */
    fun ftsQuery(query: String): String? {
        val words = normalize(query).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return null
        return words.joinToString(" ") { "${it.replace("\"", "")}*" }
    }
}
