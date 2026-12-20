#!/usr/bin/env python3
"""Rewrites the per-city table in docs/DATA_SOURCES_AND_LICENSES.md from
data/sources_registry.json, so the doc and the registry cannot drift apart."""
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
DOC = ROOT / "docs" / "DATA_SOURCES_AND_LICENSES.md"
REGISTRY = ROOT / "data" / "sources_registry.json"
BEGIN, END = "<!-- registry:begin -->", "<!-- registry:end -->"


def main():
    datasets = json.loads(REGISTRY.read_text(encoding="utf-8"))["datasets"]
    rows = ["| City | Country | System | Content | Licence | Collected | Validated |",
            "|---|---|---|---|---|---|---|"]
    for d in sorted(datasets, key=lambda d: (d["country"], d["city"])):
        rows.append("| {city} | {country} | {system} | {contentType} | [{license}]({licenseUrl}) | {c} | {lastValidatedAt} |"
                    .format(c=d["collectedAt"][:10], **d))
    table = "\n".join(rows)
    text = DOC.read_text(encoding="utf-8")
    text = re.sub(re.escape(BEGIN) + ".*?" + re.escape(END), BEGIN + "\n" + table + "\n" + END, text, flags=re.S)
    DOC.write_text(text, encoding="utf-8")
    print(f"{len(datasets)} datasets written to {DOC.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
