package br.com.ddmsoftware.metromaps.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class SearchHit(val kind: String, val entityId: String, val cityId: String)

@Dao
interface CatalogDao {
    @Query("SELECT value FROM catalog_meta WHERE `key` = :key")
    suspend fun meta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMeta(meta: MetaEntity)

    @Query("SELECT * FROM countries")
    fun countries(): Flow<List<CountryEntity>>

    @Query("SELECT * FROM cities")
    fun cities(): Flow<List<CityEntity>>

    @Query("SELECT * FROM cities WHERE id = :id")
    fun city(id: String): Flow<CityEntity?>

    @Query("SELECT * FROM cities WHERE id = :id")
    suspend fun cityOnce(id: String): CityEntity?

    @Query("SELECT * FROM cities WHERE id IN (:ids)")
    suspend fun citiesByIds(ids: List<String>): List<CityEntity>

    @Query("SELECT * FROM lines WHERE cityId = :cityId ORDER BY sortOrder")
    fun linesOf(cityId: String): Flow<List<LineEntity>>

    @Query("SELECT * FROM lines WHERE id = :id")
    suspend fun line(id: String): LineEntity?

    @Query("SELECT * FROM lines WHERE id IN (:ids)")
    suspend fun linesByIds(ids: List<String>): List<LineEntity>

    @Query("SELECT * FROM stations WHERE cityId = :cityId")
    suspend fun stationsOf(cityId: String): List<StationEntity>

    @Query("SELECT * FROM stations WHERE id IN (:ids)")
    suspend fun stationsByIds(ids: List<String>): List<StationEntity>

    @Query("SELECT * FROM sources WHERE cityId = :cityId")
    fun sourcesOf(cityId: String): Flow<List<SourceEntity>>

    @Query("SELECT kind, entityId, cityId FROM search_index WHERE search_index MATCH :match LIMIT :limit")
    suspend fun searchFts(match: String, limit: Int): List<SearchHit>

    @Query("SELECT kind, entityId, cityId FROM search_index WHERE text LIKE '%' || :needle || '%' LIMIT :limit")
    suspend fun searchSubstring(needle: String, limit: Int): List<SearchHit>

    @Query("DELETE FROM countries")
    suspend fun clearCountries()

    @Query("DELETE FROM cities")
    suspend fun clearCities()

    @Query("DELETE FROM lines")
    suspend fun clearLines()

    @Query("DELETE FROM stations")
    suspend fun clearStations()

    @Query("DELETE FROM sources")
    suspend fun clearSources()

    @Query("DELETE FROM search_index")
    suspend fun clearSearch()

    @Insert
    suspend fun insertCountries(items: List<CountryEntity>)

    @Insert
    suspend fun insertCities(items: List<CityEntity>)

    @Insert
    suspend fun insertLines(items: List<LineEntity>)

    @Insert
    suspend fun insertStations(items: List<StationEntity>)

    @Insert
    suspend fun insertSources(items: List<SourceEntity>)

    @Insert
    suspend fun insertSearch(items: List<SearchEntity>)

    /** Replaces the whole catalog in one transaction. Favorites and recents are untouched. */
    @Transaction
    suspend fun replaceCatalog(
        countries: List<CountryEntity>,
        cities: List<CityEntity>,
        lines: List<LineEntity>,
        stations: List<StationEntity>,
        sources: List<SourceEntity>,
        search: List<SearchEntity>,
        version: String,
    ) {
        clearSearch(); clearSources(); clearStations(); clearLines(); clearCities(); clearCountries()
        insertCountries(countries)
        insertCities(cities)
        insertLines(lines)
        insertStations(stations)
        insertSources(sources)
        insertSearch(search)
        putMeta(MetaEntity(KEY_CATALOG_VERSION, version))
    }

    companion object {
        const val KEY_CATALOG_VERSION = "catalog_version"
        const val KEY_LEGACY_MIGRATED = "legacy_favorites_migrated"
    }
}

@Dao
interface UserDao {
    @Query("SELECT cityId FROM favorites ORDER BY addedAt DESC")
    fun favoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE cityId = :cityId")
    suspend fun removeFavorite(cityId: String)

    @Query("SELECT cityId FROM recents ORDER BY viewedAt DESC LIMIT :limit")
    fun recentIds(limit: Int): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markViewed(recent: RecentEntity)
}
