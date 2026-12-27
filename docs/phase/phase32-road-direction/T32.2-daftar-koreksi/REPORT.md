---
Phase: phase32-road-direction
Status: done
Depends on: T32.1
Related: D-288
---

# Laporan — T32.2: Skrip pembuat daftar koreksi

**Tanggal:** 2026-12-27
**Branch:** `feature/T32.2-daftar-koreksi`

## Ringkasan
`scripts/maps/build-oneway-fixes` membandingkan paket 38 provinsi dengan data OSM 2026-12-24 dan menulis daftar ruas satu arah yang terbalik: 1.907 koreksi di 984 petak, dari 108.534 garis satu arah. Ukurannya 15.776 byte. Cara menjalankan ada di `scripts/maps/README.md`.

## Bahan
- 38 paket `maps-2026-12`, SHA-256 cocok dengan `regions.json`.
- `indonesia-261224.osm.pbf` dari Geofabrik, MD5 cocok. Tanggalnya sama dengan build paket.
- pyosmium di venv sementara. Alat ini hanya dipakai di Mac, tidak masuk aplikasi.

## Cara kerja
- Setiap garis dicocokkan dengan jalan OSM tiap ±1 m. Arah hanya dinilai kalau ada jalan yang jelas dalam ±2,4 m.
- Pergantian arah hanya diterima di ujung jalan OSM, karena di situlah jalan disambung. Kalau tidak, garisnya dibiarkan: 13 garis.
- Kalau titik sambungan sudah dihilangkan dari petak, koreksinya menyertakan titik potong baru.

## Tes
`python3 -m unittest scripts/maps/test_oneway.py`: 12 tes lulus.
