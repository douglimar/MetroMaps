package br.com.ddmsoftware.metromaps.data

import br.com.ddmsoftware.metromaps.catalog.CatalogLoadResult
import br.com.ddmsoftware.metromaps.catalog.parseColour
import br.com.ddmsoftware.metromaps.database.CatalogDao
import br.com.ddmsoftware.metromaps.database.CityEntity
import br.com.ddmsoftware.metromaps.database.CountryEntity
import br.com.ddmsoftware.metromaps.database.LineEntity
import br.com.ddmsoftware.metromaps.database.SearchEntity
import br.com.ddmsoftware.metromaps.database.SourceEntity
import br.com.ddmsoftware.metromaps.database.StationEntity
import br.com.ddmsoftware.metromaps.domain.usecase.SearchText

/** Turns a verified bundled catalog into database rows and writes them in one transaction. */
internal class CatalogImporter(private val dao: CatalogDao) {

    suspend fun import(result: CatalogLoadResult, version: String) {
        val countries = result.countries.countries
            .filterKeys { code -> result.cities.any { it.city.country == code } }
            .map { (code, entry) -> CountryEntity(code, entry.continent, JsonColumns.encodeNames(entry.names)) }

        val cities = mutableListOf<CityEntity>()
        val lines = mutableListOf<LineEntity>()
        val stations = mutableListOf<StationEntity>()
        val sources = mutableListOf<SourceEntity>()
        val search = mutableListOf<SearchEntity>()

        for (v in result.cities) {
            val c = v.city
            cities += CityEntity(
                id = c.id, country = c.country, continent = c.continent,
                namesJson = JsonColumns.encodeNames(c.names),
                systemsJson = JsonColumns.encodeList(c.systems),
                operatorsJson = JsonColumns.encodeList(c.operators),
                lineCount = c.lineCount, stationCount = c.stationCount, interchangeCount = c.interchangeCount,
                south = c.bounds[0], west = c.bounds[1], north = c.bounds[2], east = c.bounds[3],
                dataVersion = c.dataVersion, assetPath = v.manifest.path,
            )
            val countryNames = result.countries.countries[c.country]?.names?.values.orEmpty()
            search += SearchEntity("city", c.id, c.id, indexText(c.names.values + countryNames + c.systems))

            v.lines.forEachIndexed { i, l ->
                lines += LineEntity(
                    id = l.id, cityId = c.id, ref = l.ref, namesJson = JsonColumns.encodeNames(l.name),
                    colour = parseColour(l.colour), network = l.network, operator = l.operator, mode = l.mode,
                    stationsJson = JsonColumns.encodeList(l.stations), branchesJson = JsonColumns.encodeNested(l.branches),
                    sortOrder = i,
                )
                search += SearchEntity("line", l.id, c.id, indexText(l.name.values + l.ref))
            }
            v.stations.forEach { s ->
                stations += StationEntity(
                    id = s.id, cityId = c.id, namesJson = JsonColumns.encodeNames(s.name), lat = s.lat, lon = s.lon,
                    linesJson = JsonColumns.encodeList(s.lines), interchange = s.interchange,
                    transfersJson = JsonColumns.encodeList(s.transfers),
                )
                search += SearchEntity("station", s.id, c.id, indexText(s.name.values))
            }
            v.attribution.datasets.forEach { d ->
                sources += SourceEntity(
                    cityId = c.id, content = d.content, source = d.source, sourceUrl = d.sourceUrl, author = d.author,
                    licenseName = d.license.name, licenseUrl = d.license.url, attribution = d.attribution,
                    attributionUrl = d.attributionUrl, retrievedAt = d.retrievedAt,
                )
            }
        }
        dao.replaceCatalog(countries, cities, lines, stations, sources, search, version)
    }

    private fun indexText(parts: Collection<String>): String =
        parts.filter { it.isNotBlank() }.map(SearchText::normalize).distinct().joinToString(" ")
}
