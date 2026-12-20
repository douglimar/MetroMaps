package br.com.ddmsoftware.metromaps.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ddmsoftware.metromaps.catalog.AssetSource
import br.com.ddmsoftware.metromaps.catalog.BundledCatalog
import br.com.ddmsoftware.metromaps.database.CatalogDao
import br.com.ddmsoftware.metromaps.database.MetroDatabase
import br.com.ddmsoftware.metromaps.domain.model.CatalogStatus
import br.com.ddmsoftware.metromaps.domain.model.SearchResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the repository against the real bundled assets of :app, so the test fails if the
 * generated catalog stops loading, verifying or indexing.
 */
@RunWith(AndroidJUnit4::class)
class OfflineCatalogRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: MetroDatabase
    private val assets = AssetSource { File(ASSETS_DIR, it).inputStream() }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, MetroDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private fun repository(language: String = "en", migration: LegacyFavoritesMigration? = null) =
        OfflineCatalogRepository(
            BundledCatalog(assets), db.catalogDao(), db.userDao(),
            { language }, Dispatchers.Unconfined, migration,
        )

    @Test
    fun loadsBundledCatalogAndBuildsMap() = runBlocking {
        val repo = repository()
        repo.ensureLoaded()
        val status = repo.status.value
        assertTrue(status is CatalogStatus.Ready)
        assertEquals(0, (status as CatalogStatus.Ready).rejectedCities.size)

        val lisbon = repo.cities().first().single { it.id == "lisbon" }
        assertEquals("Lisbon", lisbon.name)
        val map = repo.cityMap("lisbon")
        assertNotNull(map)
        map!!
        assertEquals(4, map.lines.size)
        assertTrue(map.stations.size > 40)
        assertTrue(map.lines.all { it.paths.isNotEmpty() })
    }

    @Test
    fun cityNamesFollowLanguage() = runBlocking {
        val repo = repository("pt-BR")
        repo.ensureLoaded()
        assertEquals("Lisboa", repo.cities().first().single { it.id == "lisbon" }.name)
    }

    @Test
    fun searchFindsCitiesAndStationsIgnoringAccents() = runBlocking {
        val repo = repository()
        repo.ensureLoaded()
        assertTrue(repo.search("lisb").first() is SearchResult.City)
        val stations = repo.search("sao sebastiao").filterIsInstance<SearchResult.Station>()
        assertTrue(stations.any { it.station.id == "lisbon-sao-sebastiao" })
        assertTrue(repo.search("zzzz-not-a-place").isEmpty())
    }

    @Test
    fun reloadKeepsFavoritesAndSkipsReimportWhenVersionUnchanged() = runBlocking {
        val repo = repository()
        repo.ensureLoaded()
        val favorites = LocalFavoritesRepository(db.userDao())
        favorites.setFavorite("lisbon", true)
        val version = db.catalogDao().meta(CatalogDao.KEY_CATALOG_VERSION)

        val again = repository()
        again.ensureLoaded()
        assertEquals(setOf("lisbon"), favorites.favoriteIds().first())
        assertEquals(version, db.catalogDao().meta(CatalogDao.KEY_CATALOG_VERSION))
        favorites.setFavorite("lisbon", false)
        assertTrue(favorites.favoriteIds().first().isEmpty())
    }

    @Test
    fun legacyFavoritesAreMigratedByName() = runBlocking {
        val file = context.getDatabasePath(LegacyFavoritesMigration.LEGACY_DB)
        file.parentFile?.mkdirs()
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL("CREATE TABLE favoriteMaps (maps_ID INTEGER, maps_Name TEXT)")
            it.execSQL("INSERT INTO favoriteMaps VALUES (1, 'Lisboa'), (2, 'Atlantis')")
        }
        repository(migration = LegacyFavoritesMigration(context)).ensureLoaded()
        assertEquals(setOf("lisbon"), LocalFavoritesRepository(db.userDao()).favoriteIds().first())
        assertFalse(file.exists())
    }

    @Test
    fun linkedStationsWithOtherNamesAreTransfers() = runBlocking {
        val repo = repository()
        repo.ensureLoaded()
        val peru = repo.cityMap("buenos_aires")!!.stations.single { it.id == "buenos-aires-peru" }
        assertTrue(peru.isInterchange)
        assertTrue("buenos-aires-catedral" in peru.transferIds)
    }

    @Test
    fun unknownCityHasNoMap() = runBlocking {
        val repo = repository()
        repo.ensureLoaded()
        assertNull(repo.cityMap("atlantis"))
    }

    private companion object {
        val ASSETS_DIR = File("../app/src/main/assets")
    }
}
