package br.com.ddmsoftware.metromaps.database

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Catalog tables are rebuilt from the bundled files whenever the catalog version changes.
 * User tables (favorites, recents) are never cleared by that rebuild.
 * Localised names are stored as JSON objects {"default": ..., "en": ..., ...}.
 */

@Entity(tableName = "countries")
data class CountryEntity(
    @PrimaryKey val code: String,
    val continent: String,
    val namesJson: String,
)

@Entity(tableName = "cities", indices = [Index("country"), Index("continent")])
data class CityEntity(
    @PrimaryKey val id: String,
    val country: String,
    val continent: String,
    val namesJson: String,
    val systemsJson: String,
    val operatorsJson: String,
    val lineCount: Int,
    val stationCount: Int,
    val interchangeCount: Int,
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
    val dataVersion: String,
    val assetPath: String,
)

@Entity(tableName = "lines", indices = [Index("cityId")])
data class LineEntity(
    @PrimaryKey val id: String,
    val cityId: String,
    val ref: String,
    val namesJson: String,
    val colour: Long,
    val network: String?,
    val operator: String?,
    val mode: String?,
    val stationsJson: String,
    val branchesJson: String,
    val sortOrder: Int,
)

@Entity(tableName = "stations", indices = [Index("cityId")])
data class StationEntity(
    @PrimaryKey val id: String,
    val cityId: String,
    val namesJson: String,
    val lat: Double,
    val lon: Double,
    val linesJson: String,
    val interchange: Boolean,
    val transfersJson: String = "[]",
)

@Entity(tableName = "sources", indices = [Index("cityId")])
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val cityId: String,
    val content: String,
    val source: String,
    val sourceUrl: String,
    val author: String,
    val licenseName: String,
    val licenseUrl: String,
    val attribution: String,
    val attributionUrl: String,
    val retrievedAt: String?,
)

/** Full-text index over every name variant of cities, countries, lines and stations. */
@Fts4
@Entity(tableName = "search_index")
data class SearchEntity(
    val kind: String,
    val entityId: String,
    val cityId: String,
    /** Normalised text: lower case, no accents. */
    val text: String,
)

@Entity(tableName = "catalog_meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val cityId: String,
    val addedAt: Long,
)

@Entity(tableName = "recents")
data class RecentEntity(
    @PrimaryKey val cityId: String,
    val viewedAt: Long,
)
