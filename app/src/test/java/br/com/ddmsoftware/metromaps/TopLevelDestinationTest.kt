package br.com.ddmsoftware.metromaps

import br.com.ddmsoftware.metromaps.navigation.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class TopLevelDestinationTest {

    @Test
    fun `bottom navigation has home explore favorites and settings in order`() {
        assertEquals(
            listOf("home", "explore", "favorites", "settings"),
            TopLevelDestination.entries.map { it.route },
        )
    }

    @Test
    fun `routes are unique`() {
        val routes = TopLevelDestination.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }
}
