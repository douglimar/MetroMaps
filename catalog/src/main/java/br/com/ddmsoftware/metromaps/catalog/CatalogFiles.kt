package br.com.ddmsoftware.metromaps.catalog

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Kotlin mirror of the files written by tools/osm_pipeline/build_catalog.py.
 * Unknown keys are ignored so newer files stay readable by older code.
 */

@Serializable
data class Manifest(
    val schemaVersion: Int,
    val catalogVersion: String? = null,
    val generatedAt: String? = null,
    val cities: List<ManifestCity> = emptyList(),
)

@Serializable
data class ManifestCity(
    val id: String,
    val path: String,
    val version: String,
    val license: String,
    val source: String,
    val files: List<ManifestFile>,
)

@Serializable
data class ManifestFile(
    val name: String,
    val format: String,
    val size: Long,
    val sha256: String,
)

@Serializable
data class CountriesFile(
    val languages: List<String> = emptyList(),
    val continents: Map<String, Map<String, String>> = emptyMap(),
    val countries: Map<String, CountryEntry> = emptyMap(),
)

@Serializable
data class CountryEntry(
    val continent: String,
    val names: Map<String, String>,
)

@Serializable
data class CityFile(
    val schemaVersion: Int,
    val id: String,
    val names: Map<String, String>,
    val country: String,
    val continent: String,
    val systems: List<String> = emptyList(),
    val operators: List<String> = emptyList(),
    val modes: List<String> = emptyList(),
    val lineCount: Int,
    val stationCount: Int,
    val interchangeCount: Int = 0,
    val bounds: List<Double>,
    val dataVersion: String,
    val osmTimestamp: String? = null,
)

@Serializable
data class LineEntry(
    val id: String,
    val ref: String = "",
    val name: Map<String, String>,
    val colour: String,
    val colourSource: String? = null,
    val textColour: String? = null,
    val network: String? = null,
    val operator: String? = null,
    val mode: String? = null,
    val geometry: List<List<List<Double>>> = emptyList(),
    val osm: List<String> = emptyList(),
    val stations: List<String> = emptyList(),
    val branches: List<List<String>> = emptyList(),
)

@Serializable
data class StationEntry(
    val id: String,
    val name: Map<String, String>,
    val lat: Double,
    val lon: Double,
    val lines: List<String> = emptyList(),
    val interchange: Boolean = false,
    /** Stations with another name linked to this one by a walking transfer (OSM stop_area_group). */
    val transfers: List<String> = emptyList(),
)

@Serializable
data class AttributionFile(val datasets: List<AttributionDataset> = emptyList())

@Serializable
data class AttributionDataset(
    val content: String,
    val source: String,
    val sourceUrl: String,
    val author: String,
    val license: LicenseInfo,
    val attribution: String,
    val attributionUrl: String,
    val retrievedAt: String? = null,
    val osmTimestamp: String? = null,
)

@Serializable
data class LicenseInfo(
    val name: String,
    val spdx: String? = null,
    val url: String,
)

/** Splits a names map into the local default and the per-language translations. */
fun Map<String, String>.defaultName(): String = this["default"] ?: this["en"] ?: values.firstOrNull().orEmpty()

fun Map<String, String>.translations(): Map<String, String> = filterKeys { it != "default" }

/** "#RRGGBB" to opaque ARGB. Invalid values give a neutral grey. */
fun parseColour(hex: String?): Long {
    val v = hex?.removePrefix("#") ?: return 0xFF757575
    return if (v.length == 6 && v.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        0xFF000000 or v.toLong(16)
    } else {
        0xFF757575
    }
}
