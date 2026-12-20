package br.com.ddmsoftware.metromaps.data

import br.com.ddmsoftware.metromaps.database.FavoriteEntity
import br.com.ddmsoftware.metromaps.database.RecentEntity
import br.com.ddmsoftware.metromaps.database.UserDao
import br.com.ddmsoftware.metromaps.domain.model.CitySummary
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.repository.FavoritesRepository
import br.com.ddmsoftware.metromaps.domain.repository.RecentsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class LocalFavoritesRepository(private val userDao: UserDao, private val clock: () -> Long = System::currentTimeMillis) :
    FavoritesRepository {
    override fun favoriteIds(): Flow<Set<String>> = userDao.favoriteIds().map { it.toSet() }

    override suspend fun setFavorite(cityId: String, favorite: Boolean) {
        if (favorite) userDao.addFavorite(FavoriteEntity(cityId, clock())) else userDao.removeFavorite(cityId)
    }
}

class LocalRecentsRepository(
    private val userDao: UserDao,
    private val catalog: CatalogRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : RecentsRepository {
    override fun recentCities(limit: Int): Flow<List<CitySummary>> =
        combine(userDao.recentIds(limit), catalog.cities()) { ids, cities ->
            val byId = cities.associateBy { it.id }
            ids.mapNotNull { byId[it] }
        }

    override suspend fun markViewed(cityId: String) = userDao.markViewed(RecentEntity(cityId, clock()))
}

