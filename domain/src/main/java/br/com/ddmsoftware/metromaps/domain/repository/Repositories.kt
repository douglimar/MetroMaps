package br.com.ddmsoftware.metromaps.domain.repository

import br.com.ddmsoftware.metromaps.domain.model.CatalogStatus
import br.com.ddmsoftware.metromaps.domain.model.CityDetails
import br.com.ddmsoftware.metromaps.domain.model.CityMap
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.model.Country
import br.com.ddmsoftware.metromaps.domain.model.LineDetails
import br.com.ddmsoftware.metromaps.domain.model.SearchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Read access to the bundled, offline catalog. All data is local. */
interface CatalogRepository {
    val status: StateFlow<CatalogStatus>

    /** Loads the bundled catalog into the local database if needed. Safe to call twice. */
    suspend fun ensureLoaded()

    fun cities(): Flow<List<CitySummary>>

    fun countries(): Flow<List<Country>>

    fun city(cityId: String): Flow<CityDetails?>

    suspend fun line(lineId: String): LineDetails?

    /** Lines and stations with geometry, read from the bundled files on demand. */
    suspend fun cityMap(cityId: String): CityMap?

    suspend fun search(query: String, limit: Int = 50): List<SearchResult>
}

interface FavoritesRepository {
    fun favoriteIds(): Flow<Set<String>>

    suspend fun setFavorite(cityId: String, favorite: Boolean)
}

interface RecentsRepository {
    fun recentCities(limit: Int = 10): Flow<List<CitySummary>>

    suspend fun markViewed(cityId: String)
}
