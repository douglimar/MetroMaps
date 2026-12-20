package br.com.ddmsoftware.metromaps.domain.model

/**
 * A name in several languages. [default] is the local name as written in the source data;
 * [byLanguage] holds translations keyed by BCP 47 tag ("en", "pt-BR", "zh-CN", ...).
 */
data class LocalizedText(
    val default: String,
    val byLanguage: Map<String, String> = emptyMap(),
) {
    /**
     * Best text for [languageTag]: exact tag, then the base language, then [default].
     * "pt-PT" falls back to "pt-BR", "zh-TW" to "zh-CN" when nothing closer exists.
     */
    fun resolve(languageTag: String): String {
        byLanguage[languageTag]?.let { return it }
        val base = languageTag.substringBefore('-')
        byLanguage[base]?.let { return it }
        byLanguage.entries.firstOrNull { it.key.substringBefore('-') == base }?.let { return it.value }
        return default
    }

    /** Every distinct spelling, used to build the search index. */
    fun allVariants(): Set<String> = (byLanguage.values + default).toSet()
}
