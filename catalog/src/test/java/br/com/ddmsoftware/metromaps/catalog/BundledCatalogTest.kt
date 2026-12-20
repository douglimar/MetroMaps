package br.com.ddmsoftware.metromaps.catalog

import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BundledCatalogTest {

    private val city = """{"schemaVersion":1,"id":"testville","names":{"en":"Testville"},"country":"PT","continent":"europe",
        |"lineCount":1,"stationCount":2,"bounds":[0.0,0.0,1.0,1.0],"dataVersion":"2026.12.20"}""".trimMargin()
    private val lines = """[{"id":"testville-a","ref":"A","name":{"default":"Line A"},"colour":"#FF0000",
        |"geometry":[[[0.0,0.0],[1.0,1.0]]],"stations":["s1","s2"]}]""".trimMargin()
    private val stations = """[{"id":"s1","name":{"default":"One"},"lat":0.0,"lon":0.0,"lines":["testville-a"]},
        |{"id":"s2","name":{"default":"Two"},"lat":1.0,"lon":1.0,"lines":["testville-a"]}]""".trimMargin()
    private val attribution = """{"datasets":[{"content":"lines","source":"OpenStreetMap","sourceUrl":"https://www.openstreetmap.org",
        |"author":"OpenStreetMap contributors","license":{"name":"ODbL","url":"https://opendatacommons.org/licenses/odbl/1-0/"},
        |"attribution":"© OpenStreetMap contributors","attributionUrl":"https://www.openstreetmap.org/copyright"}]}""".trimMargin()
    private val countries = """{"countries":{"PT":{"continent":"europe","names":{"en":"Portugal"}}}}"""

    private fun files(tamper: Boolean = false): Map<String, ByteArray> {
        val base = "metro_maps/europe/testville"
        val content = mapOf("city.json" to city, "lines.json" to lines, "stations.json" to stations, "attribution.json" to attribution)
            .mapValues { it.value.toByteArray() }
        val entries = content.entries.joinToString(",") { (name, bytes) ->
            """{"name":"$name","format":"application/json","size":${bytes.size},"sha256":"${BundledCatalog.sha256Hex(bytes)}"}"""
        }
        val manifest = """{"schemaVersion":1,"catalogVersion":"2026.12.20","cities":[{"id":"testville","path":"$base",
            |"version":"2026.12.20","license":"ODbL-1.0","source":"OpenStreetMap","files":[$entries]}]}""".trimMargin()
        val out = content.mapKeys { "$base/${it.key}" }.toMutableMap()
        if (tamper) out["$base/lines.json"] = lines.replace("#FF0000", "#00FF00").toByteArray()
        out[BundledCatalog.MANIFEST] = manifest.toByteArray()
        out[BundledCatalog.COUNTRIES] = countries.toByteArray()
        return out
    }

    private fun source(map: Map<String, ByteArray>) = AssetSource { path ->
        ByteArrayInputStream(map[path] ?: throw FileNotFoundException(path))
    }

    @Test
    fun `loads a city whose files match the manifest`() {
        val result = BundledCatalog(source(files())).load()
        assertEquals(1, result.cities.size)
        assertTrue(result.rejected.isEmpty())
        val c = result.cities.single()
        assertEquals("Testville", c.city.names["en"])
        assertEquals(listOf("s1", "s2"), c.lines.single().stations)
        assertEquals(2, c.stations.size)
    }

    @Test
    fun `rejects a city with an altered file instead of crashing`() {
        val result = BundledCatalog(source(files(tamper = true))).load()
        assertTrue(result.cities.isEmpty())
        assertTrue(result.rejected.getValue("testville").contains("checksum"))
    }

    @Test
    fun `rejects a city with a missing file`() {
        val map = files().filterKeys { !it.endsWith("stations.json") }
        val result = BundledCatalog(source(map)).load()
        assertTrue(result.rejected.containsKey("testville"))
    }

    @Test
    fun `parses colours`() {
        assertEquals(0xFFDF096F, parseColour("#DF096F"))
        assertEquals(0xFF757575, parseColour("nope"))
    }
}
