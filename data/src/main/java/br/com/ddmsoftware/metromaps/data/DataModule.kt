package br.com.ddmsoftware.metromaps.data

import android.content.Context
import br.com.ddmsoftware.metromaps.catalog.AssetSource
import br.com.ddmsoftware.metromaps.catalog.BundledCatalog
import br.com.ddmsoftware.metromaps.database.MetroDatabase
import br.com.ddmsoftware.metromaps.domain.repository.CatalogRepository
import br.com.ddmsoftware.metromaps.domain.repository.FavoritesRepository
import br.com.ddmsoftware.metromaps.domain.repository.RecentsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): MetroDatabase = MetroDatabase.build(context)

    @Provides
    @Singleton
    fun catalogRepository(@ApplicationContext context: Context, db: MetroDatabase): CatalogRepository =
        OfflineCatalogRepository(
            bundled = BundledCatalog(AssetSource { path -> context.assets.open(path) }),
            catalogDao = db.catalogDao(),
            userDao = db.userDao(),
            language = LanguageProvider.System,
            io = Dispatchers.IO,
            legacyFavorites = LegacyFavoritesMigration(context),
        )

    @Provides
    @Singleton
    fun favoritesRepository(db: MetroDatabase): FavoritesRepository = LocalFavoritesRepository(db.userDao())

    @Provides
    @Singleton
    fun recentsRepository(db: MetroDatabase, catalog: CatalogRepository): RecentsRepository =
        LocalRecentsRepository(db.userDao(), catalog)
}
