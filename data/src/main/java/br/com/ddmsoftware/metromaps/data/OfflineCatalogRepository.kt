package br.com.ddmsoftware.metromaps.data

import br.com.ddmsoftware.metromaps.catalog.BundledCatalog
import br.com.ddmsoftware.metromaps.catalog.ManifestCity
import br.com.ddmsoftware.metromaps.catalog.parseColour
import br.com.ddmsoftware.metromaps.database.CatalogDao
import br.com.ddmsoftware.metromaps.database.CityEntity
import br.com.ddmsoftware.metromaps.database.CountryEntity
import br.com.ddmsoftware.metromaps.database.SearchHit
import br.com.ddmsoftware.metromaps.database.UserDao
import br.com.ddmsoftware.metromaps.domain.model.CatalogStatus
import br.com.ddmsoftware.metromaps.domain.model.CityDetails
import br.com.ddmsoftware.metromaps.domain.model.CityMap
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.model.Country
import br.com.ddmsoftware.metromaps.domain.model.GeoBounds
import br.com.ddmsoftware.metromaps.domain.model.LineDetails
import br.com.ddmsoftware.metromaps.domain.model.MapLine
import br.com.ddmsoftware.metromaps.domain.model.SearchResult
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.usecase.SearchText
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Catalog backed by the bundled files and the local Room database. Everything is local:
 * there is no network code in this class or below it.
 */
class OfflineCatalogRepository(
    private val bundled: BundledCatalog,
    private val catalogDao: CatalogDao,
    private val userDao: UserDao,
    private val language: LanguageProvider,
    private val io: CoroutineDispatcher,
    private val legacyFavorites: LegacyFavoritesMigration? = null,
) : CatalogRepository {

    private val _status = MutableStateFlow<CatalogStatus>(CatalogStatus.Loading)
    override val status: StateFlow<CatalogStatus> = _status.asStateFlow()
    private val mutex = Mutex()
    private var manifestCities: Map<String, ManifestCity>? = null

    override suspend fun ensureLoaded() = withContext(io) {
        mutex.withLock {
            if (_status.value is CatalogStatus.Ready) return@withLock
            _status.value = try {
                val manifest = bundled.readManifest()
                manifestCities = manifest.cities.associateBy { it.id }
                val version = "${manifest.schemaVersion}:${manifest.catalogVersion}:${manifest.generatedAt}"
                val stored = catalogDao.meta(CatalogDao.KEY_CATALOG_VERSION)
                // Files are re-verified on every start. The database is rebuilt only when
                // the bundled catalog changed (first launch or app update).
                val result = bundled.load()
                if (stored != version || result.rejected.isNotEmpty()) {
                    CatalogImporter(catalogDao).import(result, version)
                }
                legacyFavorites?.runOnce(catalogDao, userDao)
                CatalogStatus.Ready(result.cities.size, result.rejected.keys.toList())
            } catch (e: Exception) {
                CatalogStatus.Failed(e.message ?: e::class.java.simpleName)
            }
        }
    }

    private fun countryMap(entities: List<CountryEntity>): Map<String, Country> {
        val lang = language.current()
        return entities.associate { it.code to it.toDomain(lang) }
    }

    override fun cities(): Flow<List<CitySummary>> =
        combine(catalogDao.cities(), catalogDao.countries(), userDao.favoriteIds()) { cities, countries, favs ->
            val lang = language.current()
            val byCode = countryMap(countries)
            val favSet = favs.toSet()
            cities.mapNotNull { c -> byCode[c.country]?.let { c.toSummary(lang, it, c.id in favSet) } }
                .sortedBy { SearchText.normalize(it.name) }
        }

    override fun countries(): Flow<List<Country>> =
        catalogDao.countries().map { list -> countryMap(list).values.sortedBy { SearchText.normalize(it.name) } }

    override fun city(cityId: String): Flow<CityDetails?> =
        catalogDao.city(cityId).flatMapLatest { c ->
            if (c == null) {
                flowOf(null)
            } else {
                combine(
                    catalogDao.countries(),
                    catalogDao.linesOf(cityId),
                    catalogDao.sourcesOf(cityId),
                    userDao.favoriteIds(),
                ) { countries, lines, sources, favs ->
                    val lang = language.current()
                    val country = countryMap(countries)[c.country] ?: return@combine null
                    CityDetails(
                        summary = c.toSummary(lang, country, cityId in favs),
                        operators = JsonColumns.decodeList(c.operatorsJson),
                        interchangeCount = c.interchangeCount,
                        dataVersion = c.dataVersion,
                        bounds = c.bounds(),
                        lines = lines.map { it.toSummary(lang) },
                        sources = sources.map { it.toDomain() },
                    )
                }
            }
        }

    override suspend fun line(lineId: String): LineDetails? = withContext(io) {
        val l = catalogDao.line(lineId) ?: return@withContext null
        val lang = language.current()
        val main = JsonColumns.decodeList(l.stationsJson)
        val branches = JsonColumns.decodeNested(l.branchesJson)
        val byId = catalogDao.stationsByIds((main + branches.flatten()).distinct()).associateBy { it.id }
        LineDetails(
            summary = l.toSummary(lang),
            network = l.network,
            operator = l.operator,
            stations = main.mapNotNull { byId[it]?.toSummary(lang) },
            branches = branches.map { b -> b.mapNotNull { byId[it]?.toSummary(lang) } },
        )
    }

    override suspend fun cityMap(cityId: String): CityMap? = withContext(io) {
        val city = catalogDao.cityOnce(cityId) ?: return@withContext null
        val entry = (manifestCities ?: bundled.readManifest().cities.associateBy { it.id }.also { manifestCities = it })[cityId]
            ?: return@withContext null
        val lang = language.current()
        val lines = try {
            bundled.loadLines(entry)
        } catch (e: Exception) {
            return@withContext null // altered or missing file: the viewer shows an error, the app keeps running
        }
        CityMap(
            cityId = cityId,
            bounds = city.bounds(),
            lines = lines.map { l ->
                MapLine(
                    id = l.id,
                    ref = l.ref,
                    name = JsonColumns.decodeNames(JsonColumns.encodeNames(l.name)).resolve(lang),
                    colour = parseColour(l.colour),
                    paths = l.geometry.map { path ->
                        DoubleArray(path.size * 2).also { arr ->
                            path.forEachIndexed { i, p -> arr[2 * i] = p[0]; arr[2 * i + 1] = p[1] }
                        }
                    },
                )
            },
            stations = catalogDao.stationsOf(cityId).map { it.toSummary(lang) },
        )
    }

    override suspend fun search(query: String, limit: Int): List<SearchResult> = withContext(io) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val hits: List<SearchHit> = if (SearchText.needsSubstringSearch(trimmed)) {
            catalogDao.searchSubstring(SearchText.normalize(trimmed), limit * 2)
        } else {
            val match = SearchText.ftsQuery(trimmed) ?: return@withContext emptyList()
            catalogDao.searchFts(match, limit * 2)
        }
        if (hits.isEmpty()) return@withContext emptyList()
        val lang = language.current()
        val countries = countryMap(catalogDao.countries().first())
        val favs = userDao.favoriteIds().first().toSet()
        val cities = catalogDao.citiesByIds(hits.map { it.cityId }.distinct()).associateBy { it.id }
        val cityName = { id: String -> cities[id]?.let { JsonColumns.decodeNames(it.namesJson).resolve(lang) }.orEmpty() }
        val lines = catalogDao.linesByIds(hits.filter { it.kind == "line" }.map { it.entityId }).associateBy { it.id }
        val stations = catalogDao.stationsByIds(hits.filter { it.kind == "station" }.map { it.entityId }).associateBy { it.id }
        val needle = SearchText.normalize(trimmed)
        hits.mapNotNull { h ->
            when (h.kind) {
                "city" -> cities[h.entityId]?.let { c ->
                    countries[c.country]?.let { SearchResult.City(c.toSummary(lang, it, c.id in favs)) }
                }
                "line" -> lines[h.entityId]?.let { SearchResult.Line(it.toSummary(lang), cityName(h.cityId)) }
                "station" -> stations[h.entityId]?.let { SearchResult.Station(it.toSummary(lang), cityName(h.cityId)) }
                else -> null
            }
        }.sortedWith(
            compareBy<SearchResult> { r ->
                when (r) {
                    is SearchResult.City -> 0
                    is SearchResult.Line -> 1
                    is SearchResult.Station -> 2
                }
            }.thenBy { r -> if (SearchText.normalize(r.displayName()).startsWith(needle)) 0 else 1 }
                .thenBy { r -> SearchText.normalize(r.displayName()) },
        ).take(limit)
    }

    private fun SearchResult.displayName() = when (this) {
        is SearchResult.City -> city.name
        is SearchResult.Line -> line.name
        is SearchResult.Station -> station.name
    }

    private fun CityEntity.bounds() = GeoBounds(south, west, north, east)
}
