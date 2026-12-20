# Offline maps

Every map and dataset ships inside the APK/AAB. The app never downloads maps, never
updates them online and has no backend. Airplane mode on first launch is a supported case.

## What is bundled

```
app/src/main/assets/metro_maps/
├── manifest.json            # catalog version, cities, file sizes and SHA-256
├── countries.json           # continents and countries, names in 8 languages
└── <continent>/<city>/
    ├── city.json            # names, country, bounds, systems, line list
    ├── lines.json           # line names, colours, station order, track geometry
    ├── stations.json        # stations, coordinates, lines, interchange flag
    └── attribution.json     # source, licence and attribution for this city
```

There are no raster images. The geographic map is drawn from `lines.json` and
`stations.json` with Compose Canvas (`:maps`), so it stays sharp at any zoom and costs
a few kB per city.

## Start-up

1. `BundledCatalog` reads `manifest.json` and checks each listed file's size and SHA-256.
   A city with a missing, truncated or changed file is rejected and listed in
   `CatalogStatus.Ready.rejectedCities`; the rest of the catalog still loads. The Home
   screen shows a notice when a city was rejected.
2. `OfflineCatalogRepository` imports the catalog into Room (`world_metro_maps.db`) and
   builds the FTS4 search index. It reimports only when `catalogVersion` changes or a
   city was rejected. Favorites and recents are never touched by a reimport.
3. Track geometry is not stored in Room. `cityMap()` reads the verified `lines.json`
   when the map screen opens.
4. On the first start after updating from v1.x, favorites in the old `maps.db` are
   matched to new cities by name and the old database is deleted.

## Search

Accent- and case-insensitive (`SearchText.normalize`). Latin, Cyrillic and similar
scripts use FTS4 prefix queries; Chinese, Japanese, Korean and Thai use substring search,
since FTS4's tokenizer does not split those scripts into words. Results are ranked
cities, then lines, then stations.

## Regenerating the data

The data is built offline, before a release, by `tools/osm_pipeline/build_catalog.py`
(Python 3, standard library only):

```bash
python3 tools/osm_pipeline/build_catalog.py              # all cities in data/cities.json
python3 tools/osm_pipeline/build_catalog.py lisbon tokyo # some cities
python3 tools/osm_pipeline/build_catalog.py --refresh    # ignore the download cache
python3 tools/osm_pipeline/build_catalog.py --manifest-only
```

It queries the Overpass API once per city (cached in `tools/.cache/osm/`, not committed),
groups route variants into lines, merges stops into stations within 600 m by name,
simplifies track geometry (Douglas-Peucker, 8 m) and writes the asset files, the
manifest and `data/sources_registry.json`.

To add a city: add an entry to `data/cities.json` (id, country, names in 8 languages,
bounding box, OSM route types, optional `network_regex` and `exclude_name_regex`), run the script for that
city, review the result, bump `versionCode` and ship. Check the city's line and station
counts against the operator's published network before release.

## Size

27 cities take 3.9 MB of JSON (from 32 kB for Lisbon to about 500 kB for New York or
Beijing). Compressed in the APK they add about 0.8 MB: the release APK is 2.8 MB. Play
Asset Delivery is not needed. If it ever is, only `install-time` packs may be used.
