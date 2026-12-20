package br.com.ddmsoftware.metromaps.data

import androidx.core.os.LocaleListCompat

/** Current UI language as a BCP 47 tag; follows the per-app language when one is set. */
fun interface LanguageProvider {
    fun current(): String

    companion object {
        val System = LanguageProvider {
            LocaleListCompat.getAdjustedDefault()[0]?.toLanguageTag() ?: "en"
        }
    }
}
