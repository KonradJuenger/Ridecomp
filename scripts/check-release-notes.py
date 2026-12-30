#!/usr/bin/env python3
"""Periksa format catatan rilis yang dibaca app (T33.2). Pakai: check-release-notes.py <file>. Exit 1 bila salah."""
import re, sys
MAX_TITLE = 40
MAX_FIRST_TITLE = 24  # dua judul pertama muat dalam dua baris di kartu Beranda, layar 360 dp
MAX_DETAIL = 300  # ReleaseNotes.MAX_DETAIL_CHARS
PAIRS = [('Yang baru', "What's new"), ('Perbaikan', 'Fixes')]
bullet = re.compile(r'^- \*\*([^*]+)\.\*\*(?: (.+))?$')
sections, name = {}, None
for line in open(sys.argv[1], encoding='utf-8').read().splitlines():
    if line.startswith('## '):
        name = line[3:].strip()
        sections[name] = []
    elif name and line.startswith('- '):
        sections[name].append(line.rstrip())
bad = []
first = {line for i in (0, 1) for line in [l for pair in PAIRS for l in sections.get(pair[i], [])][:2]}
for pair in PAIRS:
    counts = [len(sections.get(n, [])) for n in pair]
    if counts[0] != counts[1]:
        bad.append(f'"{pair[0]}" berisi {counts[0]} poin, "{pair[1]}" berisi {counts[1]}')
    for n in pair:
        for line in sections.get(n, []):
            m = bullet.match(line)
            if not m:
                bad.append(f'{n}: harus "- **Judul.** Penjelasan": {line[:60]}')
            elif len(m[1]) > (limit := MAX_FIRST_TITLE if line in first else MAX_TITLE):
                bad.append(f'{n}: judul {len(m[1])} huruf, paling banyak {limit}: {m[1]}')
            elif len(m[2] or '') > MAX_DETAIL:
                bad.append(f'{n}: penjelasan {len(m[2])} huruf, paling banyak {MAX_DETAIL}: {m[1]}')
if not any(sections.get(n) for pair in PAIRS for n in pair):
    bad.append('tidak ada bagian "Yang baru" atau "Perbaikan"')
print('\n'.join(bad) if bad else 'release notes OK')
sys.exit(1 if bad else 0)
