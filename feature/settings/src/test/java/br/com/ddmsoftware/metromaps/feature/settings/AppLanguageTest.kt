package br.com.ddmsoftware.metromaps.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `ships the eight required languages plus system default`() {
        val tags = AppLanguage.entries.map { it.tag }
        assertEquals(listOf("", "pt-BR", "en", "es", "fr", "de", "it", "ja", "zh-CN"), tags)
    }

    @Test
    fun `empty or missing tag means system default`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
    }

    @Test
    fun `exact tag match is case insensitive`() {
        assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.fromTag("zh-cn"))
        assertEquals(AppLanguage.PORTUGUESE_BRAZIL, AppLanguage.fromTag("pt-BR"))
    }

    @Test
    fun `regional variant falls back to its language`() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-MX"))
        assertEquals(AppLanguage.PORTUGUESE_BRAZIL, AppLanguage.fromTag("pt-PT"))
    }

    @Test
    fun `unsupported language falls back to system default`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("ko-KR"))
    }
}
