#!/usr/bin/env python3
"""Puts the landing page together: python3 site/build.py <folder of the gh-pages checkout>"""
import base64
import pathlib
import sys

src = pathlib.Path(__file__).parent
page = (src / "page.html").read_text()
parts = {
    "{{geo}}": (src / "kaliurang.json").read_text(),
    "{{pano}}": base64.b64encode((src / "merapi.webp").read_bytes()).decode(),
    "{{js}}": "".join((src / name).read_text() for name in ("app.js", "bike.js", "scene.js")),
}
for mark, text in parts.items():
    if page.count(mark) != 1:
        sys.exit(f"page.html must hold {mark} exactly once")
    page = page.replace(mark, text)
(pathlib.Path(sys.argv[1]) / "index.html").write_text(page)
