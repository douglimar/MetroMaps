# Data sources and licences

Rule for this project: nothing is bundled unless its licence allows commercial use and
offline redistribution, and the licence is recorded here and in
[`data/sources_registry.json`](../data/sources_registry.json). When the rights to a map
are unclear, the map is left out until they are confirmed.

## Current status (delivery E3)

| Content | Source | Licence | Commercial use | Offline redistribution | Share-alike |
|---|---|---|---|---|---|
| Lines, stations, track geometry, geographic maps | OpenStreetMap, via the Overpass API | [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | Yes | Yes | Yes, for the database (see below) |
| Country and city names (8 languages) | Written for this project | Project licence | Yes | Yes | No |
| Line colours | OSM `colour` tag; a fixed palette when the tag is missing (marked `colourSource: generated`) | ODbL 1.0 / project | Yes | Yes | As above |
| Schematic maps | None bundled yet. Planned from Wikimedia Commons, file by file, only with CC0, CC BY or CC BY-SA and recorded here | n/a | n/a | n/a | n/a |
| Flags | Unicode emoji, drawn by the device font. No image files | n/a | n/a | n/a | n/a |

The 92 map images from v1.x were removed in E1: none had a verifiable licence (see the
Phase 1 report).

## OpenStreetMap (ODbL 1.0)

What the licence requires and how the app meets it:

- **Attribution.** "© OpenStreetMap contributors" is shown on every map (bottom-left
  overlay), on each city's details screen (Sources card) and in Settings > Data sources,
  which links to <https://www.openstreetmap.org/copyright>. This follows the
  [OSM Attribution Guidelines](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines).
- **Share-alike.** The JSON files under `app/src/main/assets/metro_maps/` are a
  derivative database. They are published under ODbL 1.0 in the public source
  repository, together with the script that produced them
  (`tools/osm_pipeline/build_catalog.py`). If the repository ever becomes private, the
  files must still be offered publicly under ODbL (for example as a release download).
- **Produced works.** The maps drawn on screen are Produced Works; they only need the
  attribution above.
- **Commercial use, ads.** Allowed by ODbL. No extra terms apply.
- **Overpass API use.** Data is fetched once per city at build time, with an
  identifying User-Agent and pauses between requests, never from the app.

## Per-city record

Generated from `data/sources_registry.json` by `tools/osm_pipeline/render_sources_doc.py`.
Each registry entry also holds the source URL, author, attribution text, share-alike
and legal notes required by the project spec.

<!-- registry:begin -->
| City | Country | System | Content | Licence | Collected | Validated |
|---|---|---|---|---|---|---|
| Buenos Aires | Argentina | Subte de Buenos Aires | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Melbourne | Australia | PTV - Metropolitan Trains | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Sydney | Australia | Sydney Metro | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Rio de Janeiro | Brazil | Metrô Rio | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| São Paulo | Brazil | Metrô de São Paulo | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Toronto | Canada | TTC | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Santiago | Chile | Metro de Santiago | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Beijing | China | 北京地铁 | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Shanghai | China | 上海地铁, 苏州轨道交通 | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Paris | France | Métro de Paris | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Berlin | Germany | Verkehrsverbund Berlin-Brandenburg | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Hong Kong | Hong Kong | 港鐵 MTR | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Rome | Italy | ATAC, COTRAL | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Tokyo | Japan | 東京メトロ, 都営地下鉄 | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Mexico City | Mexico | STC Metro | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Amsterdam | Netherlands | Stadsvervoer Amsterdam | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Lisbon | Portugal | Metropolitano de Lisboa | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Moscow | Russia | Московский метрополитен | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Singapore | Singapore | Mass Rapid Transit, Singapore Rail | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Seoul | South Korea | 수도권 전철 | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Barcelona | Spain | Metro de Barcelona | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Madrid | Spain | Metro de Madrid | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Bangkok | Thailand | รถไฟฟ้าบีทีเอส, Metropolitan Rapid Transit | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Dubai | United Arab Emirates | Dubai Metro | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| London | United Kingdom | London Underground | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| New York | United States | NYC Subway, PATH, Staten Island Railway | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
| Washington, D.C. | United States | Washington Metro | Geographic data: lines, stations, track geometry | [Open Database License (ODbL) 1.0](https://opendatacommons.org/licenses/odbl/1-0/) | 2026-12-20 | 2026-12-20 |
<!-- registry:end -->

## Adding a source

1. Confirm the licence on the source's own page and save its URL.
2. Add an entry to `data/sources_registry.json` with every field (city, country, system,
   source, URL, author, content type, licence, licence URL, collected date, last
   validated date, commercial use, offline redistribution, attribution, share-alike,
   legal notes).
3. Show the attribution where the content is displayed.
4. Run `render_sources_doc.py` and update this file's status table.

Not allowed: operator maps or images without a written licence, UrbanRail.Net or other
"all rights reserved" maps, Google Maps or other map tiles, and any source whose
licence forbids commercial use (NC) or derivatives (ND).
