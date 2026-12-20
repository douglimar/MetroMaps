package br.com.ddmsoftware.metromaps.data

import br.com.ddmsoftware.metromaps.catalog.defaultName
import br.com.ddmsoftware.metromaps.catalog.translations
import br.com.ddmsoftware.metromaps.database.CityEntity
import br.com.ddmsoftware.metromaps.database.CountryEntity
import br.com.ddmsoftware.metromaps.database.LineEntity
import br.com.ddmsoftware.metromaps.database.SourceEntity
import br.com.ddmsoftware.metromaps.database.StationEntity
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.model.Continent
import br.com.ddmsoftware.metromaps.domain.model.Country
import br.com.ddmsoftware.metromaps.domain.model.DataSource
import br.com.ddmsoftware.metromaps.domain.model.LineSummary
import br.com.ddmsoftware.metromaps.domain.model.LocalizedText
import br.com.ddmsoftware.metromaps.domain.model.StationSummary
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

internal object JsonColumns {
    private val json = Json { ignoreUnknownKeys = true }
    private val names = MapSerializer(String.serializer(), String.serializer())
    private val strings = ListSerializer(String.serializer())
    private val nested = ListSerializer(ListSerializer(String.serializer()))

    fun encodeNames(map: Map<String, String>): String = json.encodeToString(names, map)
    fun decodeNames(text: String): LocalizedText {
        val map = json.decodeFromString(names, text)
        return LocalizedText(map.defaultName(), map.translations())
    }
    fun encodeList(list: List<String>): String = json.encodeToString(strings, list)
    fun decodeList(text: String): List<String> = json.decodeFromString(strings, text)
    fun encodeNested(list: List<List<String>>): String = json.encodeToString(nested, list)
    fun decodeNested(text: String): List<List<String>> = json.decodeFromString(nested, text)
}

internal fun CountryEntity.toDomain(lang: String) = Country(
    code = code,
    name = JsonColumns.decodeNames(namesJson).resolve(lang),
    continent = Continent.fromId(continent) ?: Continent.EUROPE,
)

internal fun CityEntity.toSummary(lang: String, country: Country, favorite: Boolean) = CitySummary(
    id = id,
    name = JsonColumns.decodeNames(namesJson).resolve(lang),
    country = country,
    systems = JsonColumns.decodeList(systemsJson),
    lineCount = lineCount,
    stationCount = stationCount,
    isFavorite = favorite,
)

internal fun LineEntity.toSummary(lang: String) = LineSummary(
    id = id,
    cityId = cityId,
    ref = ref,
    name = JsonColumns.decodeNames(namesJson).resolve(lang),
    colour = colour,
    stationCount = JsonColumns.decodeList(stationsJson).size,
)

internal fun StationEntity.toSummary(lang: String) = StationSummary(
    id = id,
    cityId = cityId,
    name = JsonColumns.decodeNames(namesJson).resolve(lang),
    lat = lat,
    lon = lon,
    lineIds = JsonColumns.decodeList(linesJson),
    isInterchange = interchange,
    transferIds = JsonColumns.decodeList(transfersJson),
)

internal fun SourceEntity.toDomain() = DataSource(
    content = content,
    source = source,
    sourceUrl = sourceUrl,
    author = author,
    licenseName = licenseName,
    licenseUrl = licenseUrl,
    attribution = attribution,
    attributionUrl = attributionUrl,
    retrievedAt = retrievedAt,
)
