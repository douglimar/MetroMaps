package br.com.ddmsoftware.metromaps.domain

import br.com.ddmsoftware.metromaps.domain.model.Continent
import br.com.ddmsoftware.metromaps.domain.model.Country
import br.com.ddmsoftware.metromaps.domain.model.LocalizedText
import br.com.ddmsoftware.metromaps.domain.usecase.SearchText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {

    private val tokyo = LocalizedText("東京", mapOf("en" to "Tokyo", "pt-BR" to "Tóquio", "zh-CN" to "东京"))

    @Test
    fun `resolves exact language, base language and default`() {
        assertEquals("Tóquio", tokyo.resolve("pt-BR"))
        assertEquals("Tóquio", tokyo.resolve("pt-PT"))
        assertEquals("Tokyo", tokyo.resolve("en-GB"))
        assertEquals("东京", tokyo.resolve("zh-TW"))
        assertEquals("東京", tokyo.resolve("ko"))
    }

    @Test
    fun `normalizes accents case and punctuation`() {
        assertEquals("sao paulo", SearchText.normalize("São  Paulo"))
        assertEquals("baixa chiado", SearchText.normalize("Baixa-Chiado"))
    }

    @Test
    fun `builds prefix fts query`() {
        assertEquals("sao* pau*", SearchText.ftsQuery("São Pau"))
        assertNull(SearchText.ftsQuery("  "))
    }

    @Test
    fun `detects scripts that need substring search`() {
        assertTrue(SearchText.needsSubstringSearch("新宿"))
        assertTrue(SearchText.needsSubstringSearch("서울"))
        assertFalse(SearchText.needsSubstringSearch("Lisboa"))
    }

    @Test
    fun `country flag comes from regional indicators`() {
        assertEquals("🇧🇷", Country("BR", "Brasil", Continent.SOUTH_AMERICA).flag)
    }
}
