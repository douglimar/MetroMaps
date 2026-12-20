package br.com.ddmsoftware.metromaps.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Local database. Version history:
 * 1 - catalog, search index, favorites, recents (2.0.0).
 * Future versions must add a Migration so favorites and recents survive app updates.
 */
@Database(
    entities = [
        CountryEntity::class, CityEntity::class, LineEntity::class, StationEntity::class,
        SourceEntity::class, SearchEntity::class, MetaEntity::class, FavoriteEntity::class, RecentEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MetroDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao

    abstract fun userDao(): UserDao

    companion object {
        /** Not "maps.db": that name belongs to the 1.x app and is read once for migration. */
        const val NAME = "world_metro_maps.db"

        fun build(context: Context): MetroDatabase =
            Room.databaseBuilder(context, MetroDatabase::class.java, NAME).build()
    }
}
