package br.com.ddmsoftware.metromaps.catalog

import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import javax.inject.Inject
import kotlinx.serialization.json.Json

/** Reads files that ship inside the app. On Android this wraps AssetManager. */
fun interface AssetSource {
    @Throws(IOException::class)
    fun open(path: String): InputStream
}

/** One city that passed the integrity check, with everything needed to fill the database. */
data class VerifiedCity(
    val manifest: ManifestCity,
    val city: CityFile,
    val lines: List<LineEntry>,
    val stations: List<StationEntry>,
    val attribution: AttributionFile,
)

data class CatalogLoadResult(
    val manifest: Manifest,
    val countries: CountriesFile,
    val cities: List<VerifiedCity>,
    /** City id to reason, for cities left out because a file was missing or altered. */
    val rejected: Map<String, String>,
)

class CatalogIntegrityException(message: String) : Exception(message)

/**
 * Reads the bundled catalog and checks every file against the size and SHA-256 recorded
 * in manifest.json. A city with any bad file is rejected on its own; the rest still load.
 * Nothing here touches the network.
 */
class BundledCatalog @Inject constructor(private val assets: AssetSource) {

    private val json = Json { ignoreUnknownKeys = true }

    fun readManifest(): Manifest = assets.open(MANIFEST).use { json.decodeFromString(Manifest.serializer(), it.readBytes().decodeToString()) }

    fun load(): CatalogLoadResult {
        val manifest = readManifest()
        if (manifest.schemaVersion > SUPPORTED_SCHEMA) {
            throw CatalogIntegrityException("Unsupported catalog schema ${manifest.schemaVersion}")
        }
        val countries = assets.open(COUNTRIES).use { json.decodeFromString(CountriesFile.serializer(), it.readBytes().decodeToString()) }
        val verified = mutableListOf<VerifiedCity>()
        val rejected = linkedMapOf<String, String>()
        for (entry in manifest.cities) {
            try {
                verified += loadCity(entry)
            } catch (e: Exception) {
                rejected[entry.id] = e.message ?: e::class.java.simpleName
            }
        }
        return CatalogLoadResult(manifest, countries, verified, rejected)
    }

    /** Reads and verifies the line geometry of one city for the map viewer. */
    fun loadLines(entry: ManifestCity): List<LineEntry> =
        json.decodeFromString(ListSerializers.lines, verifiedText(entry, LINES))

    fun loadStations(entry: ManifestCity): List<StationEntry> =
        json.decodeFromString(ListSerializers.stations, verifiedText(entry, STATIONS))

    private fun loadCity(entry: ManifestCity): VerifiedCity {
        val required = setOf(CITY, LINES, STATIONS, ATTRIBUTION)
        val missing = required - entry.files.map { it.name }.toSet()
        if (missing.isNotEmpty()) throw CatalogIntegrityException("Manifest lists no $missing")
        val city = json.decodeFromString(CityFile.serializer(), verifiedText(entry, CITY))
        if (city.id != entry.id) throw CatalogIntegrityException("city.json id ${city.id} does not match ${entry.id}")
        return VerifiedCity(
            manifest = entry,
            city = city,
            lines = loadLines(entry),
            stations = loadStations(entry),
            attribution = json.decodeFromString(AttributionFile.serializer(), verifiedText(entry, ATTRIBUTION)),
        )
    }

    private fun verifiedText(entry: ManifestCity, name: String): String {
        val meta = entry.files.firstOrNull { it.name == name }
            ?: throw CatalogIntegrityException("$name not in manifest")
        val bytes = assets.open("${entry.path}/$name").use { it.readBytes() }
        if (bytes.size.toLong() != meta.size) {
            throw CatalogIntegrityException("$name size ${bytes.size} != ${meta.size}")
        }
        val digest = sha256Hex(bytes)
        if (!digest.equals(meta.sha256, ignoreCase = true)) {
            throw CatalogIntegrityException("$name checksum mismatch")
        }
        return bytes.decodeToString()
    }

    companion object {
        const val ROOT = "metro_maps"
        const val MANIFEST = "$ROOT/manifest.json"
        const val COUNTRIES = "$ROOT/countries.json"
        const val CITY = "city.json"
        const val LINES = "lines.json"
        const val STATIONS = "stations.json"
        const val ATTRIBUTION = "attribution.json"
        const val SUPPORTED_SCHEMA = 1

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}

private object ListSerializers {
    val lines = kotlinx.serialization.builtins.ListSerializer(LineEntry.serializer())
    val stations = kotlinx.serialization.builtins.ListSerializer(StationEntry.serializer())
}
