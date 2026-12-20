#!/usr/bin/env python3
"""Build the offline metro catalog from OpenStreetMap.

Runs on a developer machine, never in the app. For every city in data/cities.json it
downloads the metro route relations from the Overpass API (cached under
tools/.cache/osm), turns them into small JSON files and writes them to
app/src/main/assets/metro_maps/<continent>/<city>/:

    city.json         names, country, system, counts, bounds, data version
    lines.json        lines with colour, ordered stations and simplified geometry
    stations.json     stations with coordinates, lines served and interchanges
    attribution.json  source, licence and attribution text

It then writes app/src/main/assets/metro_maps/manifest.json (size and SHA-256 of every
file, checked by the app at start-up) and data/sources_registry.json (licence record).

The data is © OpenStreetMap contributors and available under the Open Database License
(ODbL 1.0). The files produced here are a derivative database under the same licence.

Usage:
    python3 tools/osm_pipeline/build_catalog.py               # all cities, use cache
    python3 tools/osm_pipeline/build_catalog.py lisbon tokyo  # some cities
    python3 tools/osm_pipeline/build_catalog.py --refresh     # download again
"""
from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import math
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / "data"
CACHE = ROOT / "tools" / ".cache" / "osm"
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "metro_maps"

OVERPASS_URL = "https://overpass-api.de/api/interpreter"
USER_AGENT = "WorldMetroMaps-data-pipeline/1.0 (build tool for an offline metro map app)"
SCHEMA_VERSION = 1
LANGS = ["en", "pt-BR", "es", "fr", "de", "it", "ja", "zh-CN"]
# OSM name:* keys that map to the app languages.
OSM_NAME_KEYS = {"en": "name:en", "pt-BR": "name:pt", "es": "name:es", "fr": "name:fr",
                 "de": "name:de", "it": "name:it", "ja": "name:ja", "zh-CN": "name:zh-Hans"}
STOP_ROLES = {"stop", "stop_entry_only", "stop_exit_only", "forward_stop", "backward_stop"}
PLATFORM_ROLES = {"platform", "platform_entry_only", "platform_exit_only"}
SIMPLIFY_METERS = 8.0
MERGE_STATION_METERS = 600.0
FALLBACK_COLOURS = ["#6B7280", "#9C6ADE", "#2E7D32", "#C2185B", "#00838F", "#EF6C00", "#5D4037", "#283593"]

LICENSE = {
    "name": "Open Database License (ODbL) 1.0",
    "spdx": "ODbL-1.0",
    "url": "https://opendatacommons.org/licenses/odbl/1-0/",
}
ATTRIBUTION_TEXT = "© OpenStreetMap contributors"
COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"


# ---------------------------------------------------------------------------- download

def _route_set(city: dict) -> str:
    s, w, n, e = city["bbox"]
    routes = "|".join(re.escape(r) for r in city["routes"])
    network = f'["network"~"{city["network_regex"]}"]' if city.get("network_regex") else ""
    return f'rel["route"~"^({routes})$"]{network}({s},{w},{n},{e})->.r;'


# Small timeout and maxsize values get a slot sooner on the busy public server, so each
# city is fetched in two lighter queries instead of one heavy "out geom".
HEADER = "[out:json][timeout:180][maxsize:268435456];"


def overpass_query(city: dict) -> str:
    """Route relations, their stop nodes, platform names and route masters (no geometry)."""
    return (
        HEADER + _route_set(city)
        + ".r out body;"
        "node(r.r)->.n;.n out body;"
        "way(r.r:\"platform\")->.p;.p out tags center;"
        'rel(br.r)["type"="route_master"];out body;'
    )


def geometry_query(city: dict) -> str:
    """Geometry of every way used by the routes."""
    return HEADER + _route_set(city) + "way(r.r);out geom qt;"


def stop_area_query(city: dict) -> str:
    """Stop areas (one station complex) and stop area groups (linked stations with
    different names, such as Perú, Catedral and Bolívar in Buenos Aires) of the stops."""
    return (
        HEADER + _route_set(city) +
        'node(r.r)->.n;way(r.r:"platform")->.w;'
        'rel(bn.n)["public_transport"="stop_area"]->.a;rel(bw.w)["public_transport"="stop_area"]->.b;'
        "(.a;.b;)->.sa;.sa out body;"
        'rel(br.sa)["public_transport"="stop_area_group"];out body;'
    )


def fetch(city: dict, refresh: bool, kind: str = "") -> dict:
    CACHE.mkdir(parents=True, exist_ok=True)
    path = CACHE / f"{city['id']}{kind}.json"
    if path.exists() and not refresh:
        return json.loads(path.read_text(encoding="utf-8"))
    query = {".areas": stop_area_query, ".geom": geometry_query}.get(kind, overpass_query)(city)
    body = urllib.parse.urlencode({"data": query}).encode()
    delay = 20
    for attempt in range(7):
        req = urllib.request.Request(OVERPASS_URL, data=body, headers={"User-Agent": USER_AGENT})
        try:
            with urllib.request.urlopen(req, timeout=400) as resp:
                raw = resp.read()
            data = json.loads(raw)
            if "elements" not in data:
                raise ValueError("no elements in response")
            if data.get("remark"):
                raise ValueError(f"overpass remark: {data['remark']}")
            data["_fetched_at"] = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
            path.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")
            return data
        except (urllib.error.URLError, TimeoutError, ValueError, json.JSONDecodeError) as exc:
            print(f"  {city['id']}: attempt {attempt + 1} failed ({exc}); retrying in {delay}s", file=sys.stderr)
            time.sleep(delay)
            delay = min(delay * 2, 300)
    raise RuntimeError(f"could not download {city['id']}")


# ---------------------------------------------------------------------------- geometry

def meters(a: tuple[float, float], b: tuple[float, float]) -> float:
    """Approximate distance in metres between two (lon, lat) points."""
    lat = math.radians((a[1] + b[1]) / 2)
    dx = math.radians(b[0] - a[0]) * math.cos(lat) * 6_371_000
    dy = math.radians(b[1] - a[1]) * 6_371_000
    return math.hypot(dx, dy)


def simplify(points: list[tuple[float, float]], tolerance: float) -> list[tuple[float, float]]:
    """Douglas-Peucker in a local metric projection."""
    if len(points) < 3:
        return points
    lat0 = math.radians(points[0][1])
    proj = [(math.radians(p[0]) * math.cos(lat0) * 6_371_000, math.radians(p[1]) * 6_371_000) for p in points]
    keep = [False] * len(points)
    keep[0] = keep[-1] = True
    stack = [(0, len(points) - 1)]
    while stack:
        i, j = stack.pop()
        (x1, y1), (x2, y2) = proj[i], proj[j]
        dx, dy = x2 - x1, y2 - y1
        norm = math.hypot(dx, dy) or 1e-9
        best, idx = -1.0, -1
        for k in range(i + 1, j):
            x, y = proj[k]
            d = abs(dy * x - dx * y + x2 * y1 - y2 * x1) / norm
            if d > best:
                best, idx = d, k
        if best > tolerance:
            keep[idx] = True
            stack += [(i, idx), (idx, j)]
    return [p for p, k in zip(points, keep) if k]


def chain_ways(ways: list[list[tuple[float, float]]]) -> list[list[tuple[float, float]]]:
    """Join ways that share end points into longer polylines (fewer, smoother strokes)."""
    pending = [list(w) for w in ways if len(w) >= 2]
    chains: list[list[tuple[float, float]]] = []
    while pending:
        chain = pending.pop(0)
        extended = True
        while extended:
            extended = False
            for k, w in enumerate(pending):
                if w[0] == chain[-1]:
                    chain += w[1:]
                elif w[-1] == chain[-1]:
                    chain += w[-2::-1]
                elif w[-1] == chain[0]:
                    chain = w[:-1] + chain
                elif w[0] == chain[0]:
                    chain = w[:0:-1] + chain
                else:
                    continue
                pending.pop(k)
                extended = True
                break
        chains.append(chain)
    return chains


# ---------------------------------------------------------------------------- helpers

def slug(text: str) -> str:
    text = unicodedata.normalize("NFKD", text)
    text = "".join(c for c in text if not unicodedata.combining(c)).lower()
    text = re.sub(r"[^a-z0-9]+", "-", text).strip("-")
    return text or "x"


def normalize_name(text: str) -> str:
    text = unicodedata.normalize("NFKD", text)
    text = "".join(c for c in text if not unicodedata.combining(c)).casefold()
    return re.sub(r"[\W_]+", " ", text).strip()


def colour(value: str | None) -> str | None:
    if not value:
        return None
    value = value.strip()
    if re.fullmatch(r"#?[0-9a-fA-F]{6}", value):
        return "#" + value.lstrip("#").upper()
    if re.fullmatch(r"#?[0-9a-fA-F]{3}", value):
        v = value.lstrip("#")
        return "#" + "".join(c * 2 for c in v).upper()
    named = {"red": "#E53935", "blue": "#1E88E5", "green": "#43A047", "yellow": "#FDD835", "orange": "#FB8C00",
             "purple": "#8E24AA", "brown": "#6D4C41", "grey": "#757575", "gray": "#757575", "pink": "#EC407A",
             "black": "#212121", "white": "#FFFFFF"}
    return named.get(value.lower())


def localized_names(tags: dict, fallback: str) -> dict:
    names = {lang: tags[key] for lang, key in OSM_NAME_KEYS.items() if tags.get(key)}
    if "zh-CN" not in names and tags.get("name:zh"):
        names["zh-CN"] = tags["name:zh"]
    return {"default": fallback, **names}


def write_json(path: Path, obj, compact: bool = False) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    if compact:
        text = json.dumps(obj, ensure_ascii=False, separators=(",", ":"))
    else:
        text = json.dumps(obj, ensure_ascii=False, indent=2)
    path.write_text(text + "\n", encoding="utf-8")


# ---------------------------------------------------------------------------- build

def attach_geometry(raw: dict, geom: dict) -> dict:
    """Copies way geometry from the geometry query onto the relation members, the shape
    "out geom" would have produced."""
    ways = {e["id"]: e["geometry"] for e in geom.get("elements", []) if e["type"] == "way" and e.get("geometry")}
    for e in raw["elements"]:
        if e["type"] == "relation":
            for m in e.get("members", []):
                if m["type"] == "way" and "geometry" not in m and m["ref"] in ways:
                    m["geometry"] = ways[m["ref"]]
    return raw


def _has_geometry(raw: dict) -> bool:
    """Caches from the older single-query format already carry geometry."""
    return any("geometry" in m for e in raw["elements"] if e["type"] == "relation" for m in e.get("members", []))


def build_city(city: dict, countries: dict, raw: dict, areas: dict | None = None) -> dict:
    elements = raw["elements"]
    # Stop area membership: stops in one stop_area are one station whatever their names;
    # stations whose stop areas share a stop_area_group are marked as interchanges.
    area_of: dict[tuple[str, int], int] = {}
    group_of_area: dict[int, int] = {}
    for e in (areas or {}).get("elements", []):
        kind = e.get("tags", {}).get("public_transport")
        for m in e.get("members", []):
            if kind == "stop_area" and m["type"] in ("node", "way"):
                area_of.setdefault((m["type"], m["ref"]), e["id"])
            elif kind == "stop_area_group" and m["type"] == "relation":
                group_of_area.setdefault(m["ref"], e["id"])
    nodes = {e["id"]: e for e in elements if e["type"] == "node"}
    platform_ways = {e["id"]: e for e in elements if e["type"] == "way"}
    routes = {e["id"]: e for e in elements if e["type"] == "relation" and e.get("tags", {}).get("type") == "route"}
    if city.get("network_regex"):
        # Applied here too, so a cached download can be refiltered without fetching again.
        net = re.compile(city["network_regex"])
        routes = {k: r for k, r in routes.items() if net.search(r["tags"].get("network", ""))}
    for word in city.get("exclude_name_regex", []):
        routes = {k: r for k, r in routes.items() if not re.search(word, r["tags"].get("name", ""))}
    masters = [e for e in elements if e["type"] == "relation" and e.get("tags", {}).get("type") == "route_master"]

    # Group route variants into lines: by route_master when present, else network + ref/name.
    groups: dict[str, dict] = {}
    claimed: set[int] = set()
    for m in masters:
        members = [mm["ref"] for mm in m.get("members", []) if mm["type"] == "relation" and mm["ref"] in routes]
        if not members:
            continue
        key = f"rm{m['id']}"
        groups[key] = {"tags": m["tags"], "osm": [f"relation/{m['id']}"], "routes": members}
        claimed.update(members)
    for rid, r in routes.items():
        if rid in claimed:
            continue
        t = r["tags"]
        key = f"{t.get('network', '')}|{t.get('ref') or t.get('name', rid)}"
        g = groups.setdefault(key, {"tags": dict(t), "osm": [], "routes": []})
        g["routes"].append(rid)
    for g in groups.values():
        g["osm"] += [f"relation/{rid}" for rid in g["routes"]]

    # Resolve every stop of every variant to a named point.
    def variant_stops(rel: dict) -> list[tuple[str, dict, tuple[float, float], int | None]]:
        out = []
        members = rel.get("members", [])
        for i, m in enumerate(members):
            role = m.get("role", "")
            is_stop = role in STOP_ROLES
            if m["type"] == "node" and not is_stop and role == "":
                tags = nodes.get(m["ref"], {}).get("tags", {})
                is_stop = tags.get("railway") == "station" or tags.get("public_transport") in ("stop_position", "station")
            if m["type"] != "node" or not is_stop:
                continue
            node = nodes.get(m["ref"])
            if not node:
                continue
            tags = node.get("tags", {})
            name, name_tags = tags.get("name"), tags
            area = area_of.get(("node", m["ref"]))
            for nxt in members[i + 1:i + 3]:
                if area is None and nxt.get("role") in PLATFORM_ROLES:
                    area = area_of.get((nxt["type"], nxt["ref"]))
            if not name:
                # PTv2 lists each stop followed by its platform: borrow the platform's name.
                for nxt in members[i + 1:i + 3]:
                    if nxt.get("role") in PLATFORM_ROLES:
                        src = nodes.get(nxt["ref"]) if nxt["type"] == "node" else platform_ways.get(nxt["ref"])
                        if src and src.get("tags", {}).get("name"):
                            name, name_tags = src["tags"]["name"], src["tags"]
                            break
            if not name:
                continue
            out.append((name, name_tags, (node["lon"], node["lat"]), area))
        return out

    # Cluster stops into stations: same normalised name within MERGE_STATION_METERS.
    stations: list[dict] = []
    by_name: dict[str, list[int]] = defaultdict(list)
    by_area: dict[int, int] = {}

    def station_for(name: str, tags: dict, pt: tuple[float, float], area: int | None) -> int:
        key = normalize_name(name)
        idx = by_area.get(area) if area is not None else None
        if idx is None:
            idx = next((i for i in by_name[key] if meters(stations[i]["_center"], pt) <= MERGE_STATION_METERS), None)
        if idx is not None:
            st = stations[idx]
            st["_points"].append(pt)
            for k, v in localized_names(tags, name).items():
                st["_names"].setdefault(k, v)
            if area is not None:
                by_area.setdefault(area, idx)
                st["_areas"].add(area)
            return idx
        stations.append({"_name": name, "_names": localized_names(tags, name), "_points": [pt], "_center": pt,
                         "_lines": set(), "_areas": {area} if area is not None else set()})
        by_name[key].append(len(stations) - 1)
        if area is not None:
            by_area[area] = len(stations) - 1
        return len(stations) - 1

    lines_out = []
    used_line_ids: set[str] = set()
    palette_i = 0
    for key, g in sorted(groups.items(), key=lambda kv: (kv[1]["tags"].get("ref") or "", kv[1]["tags"].get("name") or "")):
        t = g["tags"]
        variants, ways = [], {}
        for rid in g["routes"]:
            rel = routes[rid]
            seq = []
            for name, tags, pt, area in variant_stops(rel):
                idx = station_for(name, tags, pt, area)
                if not seq or seq[-1] != idx:
                    seq.append(idx)
            if seq:
                variants.append(seq)
            for m in rel.get("members", []):
                if m["type"] == "way" and m.get("role", "") in ("", "forward", "backward", "main") and m.get("geometry"):
                    ways[m["ref"]] = [(p["lon"], p["lat"]) for p in m["geometry"]]
        if not variants or max(len(v) for v in variants) < 2:
            continue  # a stray one-stop variant is not a line
        ref = t.get("ref") or ""
        name = t.get("name") or (routes[g["routes"][0]]["tags"].get("name")) or ref
        line_id = slug(f"{city['id']}-{ref or name}")
        while line_id in used_line_ids:
            line_id += "-x"
        used_line_ids.add(line_id)
        c = colour(t.get("colour")) or next((colour(routes[r]["tags"].get("colour")) for r in g["routes"] if colour(routes[r]["tags"].get("colour"))), None)
        colour_source = "osm"
        if not c:
            c, colour_source = FALLBACK_COLOURS[palette_i % len(FALLBACK_COLOURS)], "generated"
            palette_i += 1
        # Keep each distinct variant once, longest first: the first is the main sequence.
        uniq = []
        for v in sorted(variants, key=len, reverse=True):
            if v not in uniq and list(reversed(v)) not in uniq:
                uniq.append(v)
        for v in uniq:
            for idx in v:
                stations[idx]["_lines"].add(line_id)
        geometry = []
        for chain in chain_ways(list(ways.values())):
            pts = simplify(chain, SIMPLIFY_METERS)
            geometry.append([[round(x, 5), round(y, 5)] for x, y in pts])
        lines_out.append({
            "id": line_id,
            "ref": ref,
            "name": localized_names(t, name),
            "colour": c,
            "colourSource": colour_source,
            "textColour": colour(t.get("colour:text")),
            "network": t.get("network"),
            "operator": t.get("operator"),
            "mode": t.get("route_master") or t.get("route"),
            "_variants": uniq,
            "geometry": geometry,
            "osm": sorted(set(g["osm"])),
        })

    # Final station records with stable ids, ordered by name.
    used_station_ids: set[str] = set()
    for st in stations:
        lon = sum(p[0] for p in st["_points"]) / len(st["_points"])
        lat = sum(p[1] for p in st["_points"]) / len(st["_points"])
        st["lon"], st["lat"] = round(lon, 5), round(lat, 5)
        sid = slug(f"{city['id']}-{st['_name']}")
        while sid in used_station_ids:
            sid += "-x"
        used_station_ids.add(sid)
        st["id"] = sid
    # Linked stations (same stop_area_group, served by other lines) count as interchanges.
    by_group: dict[int, list[int]] = defaultdict(list)
    for i, st in enumerate(stations):
        for g in {group_of_area[a] for a in st["_areas"] if a in group_of_area}:
            by_group[g].append(i)
    transfers: dict[int, set[int]] = defaultdict(set)
    for members in by_group.values():
        for i in members:
            transfers[i].update(j for j in members if j != i and stations[j]["_lines"] - stations[i]["_lines"])
    stations_out = []
    for i, st in enumerate(stations):
        if not st["_lines"]:
            continue
        record = {"id": st["id"], "name": st["_names"], "lat": st["lat"], "lon": st["lon"],
                  "lines": sorted(st["_lines"]), "interchange": len(st["_lines"]) > 1 or bool(transfers[i])}
        if transfers[i]:
            record["transfers"] = sorted(stations[j]["id"] for j in transfers[i])
        stations_out.append(record)
    stations_out.sort(key=lambda s: normalize_name(s["name"]["default"]))
    for line in lines_out:
        variants = [[stations[i]["id"] for i in v] for v in line.pop("_variants")]
        line["stations"] = variants[0]
        line["branches"] = variants[1:]

    networks = Counter(r["tags"].get("network") for r in routes.values() if r["tags"].get("network"))
    operators = Counter(r["tags"].get("operator") for r in routes.values() if r["tags"].get("operator"))
    all_pts = [p for line in lines_out for chain in line["geometry"] for p in chain] or [[s["lon"], s["lat"]] for s in stations_out]
    bounds = [min(p[1] for p in all_pts), min(p[0] for p in all_pts), max(p[1] for p in all_pts), max(p[0] for p in all_pts)]
    osm_base = raw.get("osm3s", {}).get("timestamp_osm_base", raw.get("_fetched_at"))
    data_version = osm_base[:10].replace("-", ".")
    country = countries["countries"][city["country"]]

    city_out = {
        "schemaVersion": SCHEMA_VERSION,
        "id": city["id"],
        "names": city["names"],
        "country": city["country"],
        "continent": country["continent"],
        "systems": [n for n, _ in networks.most_common()],
        "operators": [n for n, _ in operators.most_common()],
        "modes": city["routes"],
        "lineCount": len(lines_out),
        "stationCount": len(stations_out),
        "interchangeCount": sum(1 for s in stations_out if s["interchange"]),
        "bounds": [round(b, 5) for b in bounds],
        "dataVersion": data_version,
        "osmTimestamp": osm_base,
        "maps": {"geographic": True, "schematic": None},
    }
    attribution = {
        "datasets": [{
            "content": "lines, stations, geometry",
            "source": "OpenStreetMap",
            "sourceUrl": "https://www.openstreetmap.org",
            "author": "OpenStreetMap contributors",
            "license": LICENSE,
            "attribution": ATTRIBUTION_TEXT,
            "attributionUrl": COPYRIGHT_URL,
            "retrievedAt": raw.get("_fetched_at"),
            "osmTimestamp": osm_base,
            "osmObjects": sorted({o for line in lines_out for o in line["osm"]}),
        }]
    }
    return {"city": city_out, "lines": lines_out, "stations": stations_out, "attribution": attribution}


def registry_entry(city: dict, built: dict, countries: dict, today: str) -> dict:
    c = built["city"]
    return {
        "id": f"{c['id']}-osm",
        "city": city["names"]["en"],
        "cityId": c["id"],
        "country": countries["countries"][city["country"]]["names"]["en"],
        "system": ", ".join(c["systems"]) or None,
        "contentType": "Geographic data: lines, stations, track geometry",
        "source": "OpenStreetMap (via Overpass API)",
        "sourceUrl": "https://www.openstreetmap.org",
        "author": "OpenStreetMap contributors",
        "license": LICENSE["name"],
        "licenseUrl": LICENSE["url"],
        "collectedAt": built["attribution"]["datasets"][0]["retrievedAt"],
        "lastValidatedAt": today,
        "commercialUse": True,
        "offlineRedistribution": True,
        "attribution": f"{ATTRIBUTION_TEXT} ({COPYRIGHT_URL})",
        "shareAlike": "Yes. The bundled JSON is a derivative database and is offered under ODbL 1.0 in the public source repository.",
        "legalNotes": "Attribution shown in the app (city details and About). Rendered maps are Produced Works; the JSON files remain under ODbL.",
        "osmObjectCount": len(built["attribution"]["datasets"][0]["osmObjects"]),
    }


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    h.update(path.read_bytes())
    return h.hexdigest()


def write_manifest(cities_cfg: list[dict], countries: dict) -> None:
    entries = []
    for city in cities_cfg:
        cont = countries["countries"][city["country"]]["continent"]
        folder = ASSETS / cont / city["id"]
        if not (folder / "city.json").exists():
            continue
        files = []
        for name in ("city.json", "lines.json", "stations.json", "attribution.json"):
            p = folder / name
            files.append({"name": name, "format": "application/json", "size": p.stat().st_size, "sha256": sha256(p)})
        meta = json.loads((folder / "city.json").read_text(encoding="utf-8"))
        entries.append({"id": city["id"], "path": f"metro_maps/{cont}/{city['id']}", "version": meta["dataVersion"],
                        "license": LICENSE["spdx"], "source": "OpenStreetMap", "files": files})
    versions = sorted(e["version"] for e in entries)
    manifest = {
        "schemaVersion": SCHEMA_VERSION,
        # Changes whenever any bundled file changes, so the app reimports exactly then.
        "catalogVersion": (f"{versions[-1]}-" + hashlib.sha256(
            "".join(f["sha256"] for e in entries for f in e["files"]).encode()).hexdigest()[:12]) if versions else None,
        "generatedAt": dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "cities": entries,
    }
    write_json(ASSETS / "manifest.json", manifest)
    # Country and continent names travel with the catalog.
    write_json(ASSETS / "countries.json", {k: v for k, v in countries.items() if not k.startswith("_")})


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("cities", nargs="*")
    ap.add_argument("--refresh", action="store_true")
    ap.add_argument("--manifest-only", action="store_true")
    args = ap.parse_args()

    cfg = json.loads((DATA / "cities.json").read_text(encoding="utf-8"))["cities"]
    countries = json.loads((DATA / "countries.json").read_text(encoding="utf-8"))
    by_city = {c["id"]: c for c in cfg}
    unknown = [c for c in args.cities if c not in by_city]
    if unknown:
        sys.exit(f"unknown city ids: {', '.join(unknown)}")
    selected = [by_city[c] for c in args.cities] if args.cities else cfg
    reg_path = DATA / "sources_registry.json"
    registry = json.loads(reg_path.read_text(encoding="utf-8")) if reg_path.exists() else {"datasets": []}
    by_id = {d["id"]: d for d in registry["datasets"]}
    today = dt.date.today().isoformat()

    failed: list[str] = []
    if not args.manifest_only:
        for i, city in enumerate(selected):
            cached = (CACHE / f"{city['id']}.json").exists() and (CACHE / f"{city['id']}.areas.json").exists()
            print(f"[{i + 1}/{len(selected)}] {city['id']}", file=sys.stderr)
            try:
                raw = fetch(city, args.refresh)
                if not _has_geometry(raw):
                    raw = attach_geometry(raw, fetch(city, args.refresh, kind=".geom"))
            except RuntimeError as exc:
                # Keep going; the city keeps its previous assets (if any) and can be retried.
                print(f"  {exc}; skipped", file=sys.stderr)
                failed.append(city["id"])
                continue
            if not any(e["type"] == "relation" for e in raw["elements"]):
                print(f"  {city['id']}: no route relations matched the query, skipped", file=sys.stderr)
                failed.append(city["id"])
                continue
            areas_cached = (CACHE / f"{city['id']}.areas.json").exists()
            try:
                areas = fetch(city, args.refresh, kind=".areas")
            except RuntimeError as exc:
                print(f"  {exc}; stop areas skipped", file=sys.stderr)
                areas, failed = None, failed + [f"{city['id']} (stop areas)"]
            if not areas_cached:
                time.sleep(5)
            built = build_city(city, countries, raw, areas)
            c = built["city"]
            if c["lineCount"] == 0 or c["stationCount"] == 0:
                print(f"  {city['id']}: no usable lines or stations, skipped", file=sys.stderr)
                continue
            folder = ASSETS / c["continent"] / city["id"]
            write_json(folder / "city.json", c)
            write_json(folder / "lines.json", built["lines"], compact=True)
            write_json(folder / "stations.json", built["stations"], compact=True)
            write_json(folder / "attribution.json", built["attribution"])
            by_id[f"{city['id']}-osm"] = registry_entry(city, built, countries, today)
            print(f"  {c['lineCount']} lines, {c['stationCount']} stations, {c['interchangeCount']} interchanges, systems={c['systems'][:3]}", file=sys.stderr)
            if not cached and i + 1 < len(selected):
                time.sleep(10)  # be gentle with the public Overpass server

    registry = {
        "_comment": "Licence record for every dataset and map bundled in the app. Generated by tools/osm_pipeline/build_catalog.py; schematic maps are added by hand after licence review. See docs/DATA_SOURCES_AND_LICENSES.md.",
        "datasets": sorted(by_id.values(), key=lambda d: d["id"]),
    }
    write_json(reg_path, registry)
    write_manifest(cfg, countries)
    if failed:
        print(f"Not downloaded: {', '.join(failed)}. Run again to retry.", file=sys.stderr)


if __name__ == "__main__":
    main()
