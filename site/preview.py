#!/usr/bin/env python3
"""Turns a built index.html into the link preview picture page (og.jpg): python3 site/preview.py <gh-pages checkout> [height]

Then serve that folder and photograph preview.html in headless Chrome, 1200x630 for og.jpg and 1280x640 for
docs/brand/RideComp-social-preview.png. No version or download numbers in the picture, so a release does not date it.
"""
import pathlib
import sys

site = pathlib.Path(sys.argv[1])
height = int(sys.argv[2]) if len(sys.argv) > 2 else 630
css = f"""<style>
nav .l,nav .lang,.cta,.facts,.tip,.bar{{display:none!important}}
.hero{{min-height:{height}px!important;height:{height}px}}
nav{{padding:44px 60px 0!important}}.logo{{font-size:38px!important;gap:16px!important}}.logo img{{width:62px!important;height:62px!important}}
.hero .g{{padding:0 60px 52px!important;align-items:end!important;grid-template-columns:minmax(0,1.5fr) minmax(0,1fr)!important}}
.copy{{gap:28px!important;padding:64px 0 0!important}}
h1{{font-size:100px!important;line-height:.98!important;max-width:none!important;white-space:nowrap}}
.lead{{font-size:34px!important;line-height:1.25!important;font-weight:600!important;max-width:none!important;white-space:nowrap}}
</style></head>"""
page = (site / "index.html").read_text()
for old, new in (
    ("</head>", css),
    ("HP Android kamu jadi bike computer</span>", "HP Android<br>kamu jadi<br>bike computer</span>"),
    ("Kecepatan, peta, belokan, dan detak jantung di setang sepedamu. Gratis, tanpa iklan, tanpa bikin akun.",
     "Gratis, tanpa iklan, tanpa akun"),
):
    if old not in page:
        sys.exit(f"index.html no longer holds: {old}")
    page = page.replace(old, new, 1)
(site / "preview.html").write_text(page)
