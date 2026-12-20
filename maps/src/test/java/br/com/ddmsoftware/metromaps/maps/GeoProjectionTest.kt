package br.com.ddmsoftware.metromaps.maps

import br.com.ddmsoftware.metromaps.domain.model.CityMap
import br.com.ddmsoftware.metromaps.domain.model.GeoBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoProjectionTest {

    private val map = CityMap("x", GeoBounds(south = 38.7, west = -9.2, north = 38.8, east = -9.1), emptyList(), emptyList())

    @Test
    fun `north is up and east is right`() {
        val p = GeoProjection(map)
        val north = p.project(-9.15, 38.8)
        val south = p.project(-9.15, 38.7)
        val east = p.project(-9.1, 38.75)
        val west = p.project(-9.2, 38.75)
        assertTrue(north.y < south.y)
        assertTrue(east.x > west.x)
    }

    @Test
    fun `longitude is shrunk by the cosine of latitude`() {
        val p = GeoProjection(map)
        assertEquals(0.1f * kotlin.math.cos(Math.toRadians(38.75)).toFloat(), p.width, 1e-4f)
        assertEquals(0.1f, p.height, 1e-4f)
    }
}
