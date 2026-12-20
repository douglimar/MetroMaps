package br.com.ddmsoftware.metromaps.feature.settings

/**
 * Languages the app ships translations for. [tag] is a BCP 47 language tag; an empty tag
 * means "follow the device". [nativeName] is shown in its own language on purpose, so a
 * person can find their language whatever the current UI language is.
 *
 * Keep this list in sync with app/src/main/res/xml/locales_config.xml.
 */
enum class AppLanguage(val tag: String, val nativeName: String?) {
    SYSTEM("", null),
    PORTUGUESE_BRAZIL("pt-BR", "Português (Brasil)"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    ITALIAN("it", "Italiano"),
    JAPANESE("ja", "日本語"),
    CHINESE_SIMPLIFIED("zh-CN", "简体中文"),
    ;

    companion object {
        /** Maps a stored language tag back to an entry, falling back to [SYSTEM]. */
        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrEmpty()) return SYSTEM
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
                ?: entries.firstOrNull { it.tag.substringBefore('-').equals(tag.substringBefore('-'), ignoreCase = true) && it != SYSTEM }
                ?: SYSTEM
        }
    }
}
