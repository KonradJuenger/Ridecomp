# Paket peta per provinsi (T11.13)

Skrip `build-regions` memotong build peta harian **Protomaps** (data OpenStreetMap, ODbL) menjadi satu file
PMTiles per provinsi untuk peta offline RideComp. Skrip ini dijalankan di Mac pemilik dan bukan bagian dari aplikasi.
Keputusan: D-112, D-113, D-129.

## Sekali di awal

```sh
brew install pmtiles        # CLI resmi Protomaps (BSD-3)
gh auth status              # untuk mengunggah ke GitHub Release
```

## Membuat paket (±3 bulan sekali)

```sh
# 1. (Opsional) perbarui bbox 38 provinsi dari Nominatim OSM → scripts/maps/provinces.json
scripts/maps/build-regions bboxes

# 2. Potong provinsi dari build Protomaps terbaru (hanya mengunduh potongan Indonesia lewat HTTP Range,
#    bukan planet ±140 GB). Hasil di ~/RideComp-maps/<id>.pmtiles + manifest.json (SHA-256, ukuran).
scripts/maps/build-regions extract                         # semua provinsi
scripts/maps/build-regions extract --only di-yogyakarta    # satu/beberapa provinsi
scripts/maps/build-regions extract --build 20261118        # build tertentu (YYYYMMDD)

# 3. Unggah ke GitHub Release publik (diminta konfirmasi "yes")
scripts/maps/build-regions upload --release maps-2026-11

# 4. Tulis indeks wilayah yang ikut APK → app/src/main/assets/maps/regions.json, lalu commit
scripts/maps/build-regions index --release maps-2026-11
```

## Daftar koreksi arah jalan (T32.2 dan T32.7, wajib setiap paket dibuat ulang)
Build Protomaps menyambung jalan tanpa melihat arahnya, jadi sebagian jalan satu arah terbalik. `build-oneway-fixes` membandingkan semua
paket dengan OpenStreetMap dan menulis `app/src/main/assets/maps/oneway-fixes.bin`, yang ikut APK. Aturannya ada di `oneway.py`.
Bundaran tanpa tanda satu arah di OSM tergambar dua arah di paket, jadi arahnya ikut dicatat di berkas yang sama.

```sh
python3 -m venv ~/RideComp-maps/venv && ~/RideComp-maps/venv/bin/pip install osmium    # pyosmium, BSD-2
# Pakai tanggal yang SAMA dengan build paket (YYMMDD), ±1,7 GB, lalu cocokkan dengan berkas .md5 di sebelahnya
curl -fL -o ~/RideComp-maps/indonesia.osm.pbf https://download.geofabrik.de/asia/indonesia/indonesia-261224.osm.pbf
~/RideComp-maps/venv/bin/python scripts/maps/build-oneway-fixes --packs ~/RideComp-maps --osm ~/RideComp-maps/indonesia.osm.pbf --doubts doubts.txt
python3 -m unittest scripts/maps/test_oneway.py
```

Jalankan sebelum salinan paket di Mac dihapus. Geofabrik hanya menyimpan data harian beberapa waktu. `--doubts` mencatat garis yang
arahnya tidak bisa dipastikan dan dibiarkan. Hasil 2026-12-28 untuk `maps-2026-12`: 1.915 koreksi jalan satu arah dan 2.642 untuk bundaran, 32.587 byte, 15 garis dibiarkan, ±7 menit.

## Daftar sambungan jalan yang hilang (T32.6, wajib setiap paket dibuat ulang)
Paket peta tidak punya jalan di bawah sekitar 6 m, umumnya jembatan kecil dan ujung jalan di dekat simpang. `build-road-links` mencarinya
di OpenStreetMap dan menulis `app/src/main/assets/maps/road-links.bin`, yang ikut APK. Aturannya ada di `links.py`. Datanya sama dengan di atas.

```sh
~/RideComp-maps/venv/bin/pip install numpy    # BSD-3
~/RideComp-maps/venv/bin/python scripts/maps/build-road-links --packs ~/RideComp-maps --osm ~/RideComp-maps/indonesia.osm.pbf
python3 -m unittest scripts/maps/test_links.py
```

Aplikasi hanya menyambung ujung jalan sampai 1,5 m (`JOIN_END_M`, sama dengan `NEAR` di `links.py`), jadi tanpa daftar ini banyak rute memutar.
Hasil 2026-12-28 untuk `maps-2026-12`: 75.046 sambungan, 339.370 byte, ±15 menit.

## Pemeriksa rute semua provinsi (T32.5)
`route-samples` membuat rute acak di setiap provinsi beserta panjangnya menurut OpenStreetMap. `RouteSamplesTest` menghitung rute yang sama dengan mesin aplikasi. Jalankan setelah paket peta dibuat ulang atau mesin rute diubah, dengan data yang sama seperti di atas. ±20 menit.

```sh
curl -fL -o ~/RideComp-maps/indonesia.poly https://download.geofabrik.de/asia/indonesia.poly
~/RideComp-maps/venv/bin/python scripts/maps/route-samples --packs ~/RideComp-maps --osm ~/RideComp-maps/indonesia.osm.pbf --area ~/RideComp-maps/indonesia.poly --out ~/RideComp-maps/samples.tsv
RIDECOMP_ROUTE_SAMPLES=~/RideComp-maps ./gradlew :core:test --rerun --tests '*RouteSamplesTest*'    # menulis result.tsv
```

`--long` membuat rute berjarak lurus 4–15 km, `--quiet` rute di daerah yang jalannya sedikit. Simpan di folder lain bersama salinan atau tautan ke paketnya. Hasil 2026-12-29: `--quiet` 5.540 rute, semua dapat jalan. `--long` 570 rute, 2 tidak, karena melewati batas jumlah jalan.

Kolom `result.tsv`: daerah, titik awal, tujuan, panjang OSM, panjang aplikasi, jenis (`ROAD`, `NO_WAY`, `OFF_ROAD`, `TOO_FAR`), titik gagal dan nomor jalan OSM-nya, lalu garis rute aplikasi. Tanpa `--rerun` Gradle memakai hasil lama. `--seed` memberi rute acak lain. Hasil 2026-12-28 untuk `maps-2026-12`, dari 11.850 rute: 7 lebih panjang dari OSM (>50 m), 0 tidak menemukan jalan, 63 lebih pendek. Dengan `--seed 2`: 4, 0, dan 57. Rute yang lebih pendek belum tentu salah: pembandingnya hanya mencari di kotak sampel 5,5 × 5,5 km, aplikasi bisa mencari lebih jauh.

`result.tsv` selalu memakai rute terpendek, supaya bisa dibandingkan dengan OSM. Tes yang sama menulis `styles.tsv` (T41.1): daerah, gaya rute (`RouteStyle`), jenis, panjang, jumlah belokan, waktu pencarian (ms), garis. `route-kinds` merangkumnya per jenis jalan. Pakai setiap kali bobot di `RouteStyle.kt` diubah: setel dengan satu set, lalu periksa dengan set lain (`--seed 2`).

```sh
~/RideComp-maps/venv/bin/python scripts/maps/route-kinds --packs ~/RideComp-maps --routes ~/RideComp-maps/styles.tsv    # setiap rute ke-5, ±1 menit; --every 1 untuk semua
```

Hasil 2026-12-29, semua rute, terpendek → seimbang: belokan per km 3,15 → 2,43 (`--seed 2`: 3,14 → 2,39), jalan nasional 11,9% → 10,1% dari jarak (11,6% → 9,6%), setapak, trotoar, dan jalan ladang 2,9% → 1,6% (2,8% → 1,4%).

Kalau paket tanjakan (`elevation-<provinsi>.rcel`, dari rilis `elevation-2026-12`) ada di folder yang sama, tes itu juga menulis `climbs.tsv` (T41.2): daerah, lalu tanpa dan dengan data tanjakan jenis, panjang, tanjakan, waktu baca, waktu cari, dan garis. `route-climbs` merangkumnya. Hanya butuh Python.

```sh
gh release download elevation-2026-12 --dir ~/RideComp-maps --pattern '*.rcel'    # 583 MB
scripts/maps/route-climbs ~/RideComp-maps/climbs.tsv    # --places untuk tiap daerah
```

Hasil 2026-12-29, tanpa → dengan data tanjakan: total tanjakan −2,9% (`--seed 2`: −2,7%, `--long`: −4,4%, `--quiet`: −0,9%), jarak −0,1%, tanjakan bertambah di 22 dari 11.850 rute (18).

Dengan paket tanjakan yang sama, tes itu juga menulis `choices.tsv` (T41.4): daerah, waktu rute utama dan waktu pilihan lainnya (ms), lalu gaya, panjang, tanjakan, dan garis tiap rute yang ditawarkan. `route-choices` merangkumnya. Hanya butuh Python.

```sh
scripts/maps/route-choices ~/RideComp-maps/choices.tsv
```

Hasil 2026-12-29: tidak ada pilihan di 41% rute `--seed 2`, dua pilihan di 42%, tiga di 17%. Untuk `--long`: 15%, 35%, dan 50%.

## Catatan
- Zoom 0–14, sama dengan detail peta online (OpenFreeMap); MapLibre memperbesar dengan halus di atas zoom 14.
- Provinsi lebih dari 300 MB ditandai ⚠ dan perlu dipecah per kota/kabupaten. Format indeks sudah mendukung
  beberapa file per wilayah.
- File besar tidak pernah masuk git: folder keluarannya `~/RideComp-maps` (di luar repo).
- `index` hanya menulis provinsi yang ada di `~/RideComp-maps/manifest.json`. Folder itu dihapus setelah uji pertama, jadi
  saat menambah provinsi, jalankan `extract` untuk **semua** provinsi yang ingin ada di indeks (termasuk `di-yogyakarta`),
  lalu `upload` (file yang sama ditimpa) dan `index`.
- `pmtiles` dicopot dari Mac setelah T11.13 (permintaan pemilik); pasang lagi saat membuat paket, lalu copot dengan
  `HOMEBREW_NO_AUTOREMOVE=1 brew uninstall pmtiles`.
- Atribusi di peta dan catatan rilis: **© OpenStreetMap contributors, Protomaps** (ODbL 1.0).

## Uji pertama (2026-11-20)
DI Yogyakarta, build `20261118` (basemap v4.15.2): **21,3 MB**, ±22 detik, `pmtiles verify` lulus.

## 38 provinsi (2026-12-24, T27.4)
Build `20261224`, rilis `maps-2026-12`: 38 file, **1.327 MB**, terbesar Jawa Timur (114 MB), terkecil Gorontalo (6 MB). Salinan di Mac dan
`pmtiles` sudah dihapus setelah SHA-256 di GitHub dicocokkan.
