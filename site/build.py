#!/usr/bin/env python3
"""Puts the landing page together: python3 site/build.py <folder of the gh-pages checkout>"""
import base64
import json
import pathlib
import sys

import roadmap

src = pathlib.Path(__file__).parent
read = lambda *names: "".join((src / name).read_text() for name in names)
legend, road = roadmap.build(src.parent / "docs", json.loads(read("roadmap.json")))
page = (src / "page.html").read_text()
parts = {
    "{{geo}}": (src / "kaliurang.json").read_text(),
    "{{pano}}": base64.b64encode((src / "merapi.webp").read_bytes()).decode(),
    "{{js}}": read("app.js", "map.js", "opening.js") + "function start3d(){\n" + read("bike.js", "scene.js") + "}\n" + read("roadmap.js", "stand.js"),
    "{{legend}}": legend,
    "{{road}}": road,
}
for mark, text in parts.items():
    if page.count(mark) != 1:
        sys.exit(f"page.html must hold {mark} exactly once")
    page = page.replace(mark, text)
(pathlib.Path(sys.argv[1]) / "index.html").write_text(page)
