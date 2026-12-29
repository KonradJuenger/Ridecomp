"""Generate the offline city index from GeoNames via geonamescache 3.0.2 (CC BY 4.0).
Run from the repository root with the downloaded wheel as argument.
"""
import json
import sys
import zipfile
from pathlib import Path

with zipfile.ZipFile(sys.argv[1]) as wheel:
    cities = json.loads(wheel.read("geonamescache/data/cities15000.json"))
    countries = json.loads(wheel.read("geonamescache/data/countries.json"))

target = Path("app/src/main/assets/maps/cities.tsv")
with target.open("w", encoding="utf-8", newline="\n") as out:
    for city in sorted(cities.values(), key=lambda c: -c["population"]):
        code = city["countrycode"]
        country = countries.get(code, {}).get("name", code)
        print(city["name"], country, round(city["latitude"], 5), round(city["longitude"], 5), sep="\t", file=out)
