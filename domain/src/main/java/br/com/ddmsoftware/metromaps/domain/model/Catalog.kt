package br.com.ddmsoftware.metromaps.domain.model

enum class Continent(val id: String) {
    AFRICA("africa"),
    ASIA("asia"),
    EUROPE("europe"),
    NORTH_AMERICA("north_america"),
    SOUTH_AMERICA("south_america"),
    OCEANIA("oceania"),
    ;

    companion object {
        fun fromId(id: String): Continent? = entries.firstOrNull { it.id == id }
    }
}

data class Country(
    val code: String,
    val name: String,
    val continent: Continent,
) {
    /** Flag drawn from Unicode regional indicators, so no flag images are bundled. */
    val flag: String
        get() = if (code.length == 2 && code.all { it in 'A'..'Z' }) {
            code.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
        } else {
            ""
        }
}

data class CitySummary(
    val id: String,
    val name: String,
    val country: Country,
    val systems: List<String>,
    val lineCount: Int,
    val stationCount: Int,
    val isFavorite: Boolean,
)

data class CityDetails(
    val summary: CitySummary,
    val operators: List<String>,
    val interchangeCount: Int,
    val dataVersion: String,
    val bounds: GeoBounds,
    val lines: List<LineSummary>,
    val sources: List<DataSource>,
)

data class GeoBounds(val south: Double, val west: Double, val north: Double, val east: Double)

data class LineSummary(
    val id: String,
    val cityId: String,
    val ref: String,
    val name: String,
    /** ARGB colour. */
    val colour: Long,
    val stationCount: Int,
)

data class LineDetails(
    val summary: LineSummary,
    val network: String?,
    val operator: String?,
    /** Main sequence of stations, in travel order. */
    val stations: List<StationSummary>,
    /** Further branches or service patterns, each in travel order. */
    val branches: List<List<StationSummary>>,
)

data class StationSummary(
    val id: String,
    val cityId: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val lineIds: List<String>,
    val isInterchange: Boolean,
    /** Differently named stations reachable by a walking transfer. */
    val transferIds: List<String> = emptyList(),
)

data class DataSource(
    val content: String,
    val source: String,
    val sourceUrl: String,
    val author: String,
    val licenseName: String,
    val licenseUrl: String,
    val attribution: String,
    val attributionUrl: String,
    val retrievedAt: String?,
)

/** Geometry of a city's lines for the geographic map, loaded from the bundled files. */
data class CityMap(
    val cityId: String,
    val bounds: GeoBounds,
    val lines: List<MapLine>,
    val stations: List<StationSummary>,
)

data class MapLine(
    val id: String,
    val ref: String,
    val name: String,
    val colour: Long,
    /** Polylines as alternating lon, lat values. */
    val paths: List<DoubleArray>,
)

sealed interface SearchResult {
    val cityId: String

    data class City(val city: CitySummary) : SearchResult {
        override val cityId get() = city.id
    }

    data class Line(val line: LineSummary, val cityName: String) : SearchResult {
        override val cityId get() = line.cityId
    }

    data class Station(val station: StationSummary, val cityName: String) : SearchResult {
        override val cityId get() = station.cityId
    }
}

/** State of the bundled catalog after start-up checks. */
sealed interface CatalogStatus {
    data object Loading : CatalogStatus

    /** [rejectedCities] failed the integrity check and were left out. */
    data class Ready(val cityCount: Int, val rejectedCities: List<String>) : CatalogStatus

    data class Failed(val reason: String) : CatalogStatus
}
