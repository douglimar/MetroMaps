package br.com.ddmsoftware.metromaps.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import br.com.ddmsoftware.metromaps.database.CatalogDao
import br.com.ddmsoftware.metromaps.database.FavoriteEntity
import br.com.ddmsoftware.metromaps.database.MetaEntity
import br.com.ddmsoftware.metromaps.database.UserDao
import br.com.ddmsoftware.metromaps.domain.usecase.SearchText
import kotlinx.coroutines.flow.first

/**
 * Carries favorites over from the 1.x app, which kept them in "maps.db", table
 * "favoriteMaps", keyed by a drawable id that changed between builds. Only the city name
 * column ("maps_Name", in pt, en or es) is reliable, so cities are matched by name.
 * Runs once; afterwards the old file is deleted.
 */
class LegacyFavoritesMigration(private val context: Context) {

    suspend fun runOnce(catalogDao: CatalogDao, userDao: UserDao) {
        if (catalogDao.meta(CatalogDao.KEY_LEGACY_MIGRATED) != null) return
        val file = context.getDatabasePath(LEGACY_DB)
        if (file.exists()) {
            val oldNames = readNames(file.path)
            val cities = catalogDao.cities().first()
            val index = cities.flatMap { c ->
                JsonColumns.decodeNames(c.namesJson).allVariants().map { SearchText.normalize(it) to c.id }
            }
            oldNames.mapNotNull { match(SearchText.normalize(it), index) }.distinct().forEach {
                userDao.addFavorite(FavoriteEntity(it, System.currentTimeMillis()))
            }
            context.deleteDatabase(LEGACY_DB)
        }
        catalogDao.putMeta(MetaEntity(CatalogDao.KEY_LEGACY_MIGRATED, "1"))
    }

    private fun readNames(path: String): List<String> = try {
        SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT maps_Name FROM favoriteMaps", null).use { c ->
                buildList { while (c.moveToNext()) c.getString(0)?.let(::add) }
            }
        }
    } catch (e: Exception) {
        emptyList() // unreadable legacy file: nothing to migrate
    }

    companion object {
        const val LEGACY_DB = "maps.db"

        /** Exact normalised name first, then names that start with the old one ("Washington"). */
        internal fun match(old: String, index: List<Pair<String, String>>): String? =
            index.firstOrNull { it.first == old }?.second
                ?: index.firstOrNull { old.length >= 4 && it.first.startsWith(old) }?.second
    }
}
