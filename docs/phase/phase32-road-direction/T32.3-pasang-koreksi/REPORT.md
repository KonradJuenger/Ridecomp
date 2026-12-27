---
Phase: phase32-road-direction
Status: done
Depends on: T32.2, T27.0, T31.1
Related: D-288
---

# Feature Report — T32.3: Pasang daftar koreksi di aplikasi

**Tanggal:** 2026-12-27
**Branch:** `feature/T32.2-daftar-koreksi`
**Status:** Diterima pemilik 2026-12-27

## 1. Ringkasan
Aplikasi membalik ruas yang ada di daftar saat membaca jalan dari paket peta. Berlaku untuk Buat rute dan jalur balik. Tidak ada perubahan tampilan.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/wayback/DirectionFixes` | Membaca daftar. Berkas rusak dianggap kosong. |
| Domain (`:core`) | `RoadTile`, `RoadTiles` | Garis dipotong di tempat arahnya berganti, bagian yang salah dibalik. |
| Platform | `AndroidRoadTileSource` | Membaca `assets/maps/oneway-fixes.bin` sekali per proses. |

## 3. Dependency baru
Tidak ada di aplikasi.

## 4. Resource & siklus hidup
Berkas aset dibuka dan langsung ditutup dengan `use`. Isinya (1.907 koreksi) tetap di memori.

## 5. Hasil ukur
Empat kota, 3 × 3 petak per kota, dan 500 pasang titik per kota, dibandingkan dengan OSM 2026-12-27.

| Kota | Terbalik sebelum | Terbalik sesudah | Benar lalu jadi salah | Rute >50 m lebih panjang |
|---|---|---|---|---|
| Unpad, Jatinangor | 323 m | 0 | 0 | 48 → 2 |
| Bandung | 4.766 m | 0 | 0 | 148 → 112 |
| Jakarta | 8.747 m | 0 | 0 | 80 → 60 |
| Yogyakarta | 1.103 m | 292 m | 0 | 42 → 42 |

- Yogyakarta: sebagian besar sisa berasal dari jalan yang diubah di OSM setelah paket dibuat. Satu jalan, 124 m, termasuk yang tidak bisa dipastikan.
- Waktu memuat jalan (median, Mac): Unpad 11,3 → 11,7 ms, Bandung 4,9 → 5,1 ms, Jakarta 13,1 → 13,2 ms, Yogyakarta 19,1 → 19,3 ms.
- Rute yang masih lebih panjang di Bandung punya sebab lain, lihat [BUGS.md](BUGS.md) nomor 2.

## 6. Verifikasi
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug assembleRelease`: lulus.
- Titik yang sama persis, dihitung dengan kode aplikasi dan paket Jawa Barat: Unpad ke Sumedang 1.545 m → 647 m, Sumedang ke Bandung tetap 462 m.
- Emulator, build release, peta diunduh dari aplikasi: Unpad ke Sumedang 0,76 km dan garisnya mengikuti jalur ke timur, termasuk lengkungan di percabangan. Arah sebaliknya 0,76 km. Tidak ada crash. Titik diketuk dengan perkiraan, jadi jaraknya tidak sama persis dengan hitungan di atas.
- Titik awal yang jatuh di jalur ke barat menghasilkan 1,18 km karena harus putar balik dulu. Itu benar untuk jalan dua jalur.
- Jalur balik saat ride tidak dicoba di emulator. Kodenya sama dan tes unitnya lulus.
- Unit test baru: `DirectionFixesTest`, `ShippedDirectionFixesTest`, `AndroidRoadTileSourceTest`.
- Tangkapan layar pengguna cocok: 1,54 km lewat gang yang sama sebelum perbaikan, dan jalur GPX-nya sama dengan rute sesudah perbaikan.
- Code review 2026-12-27: enam catatan kecil. Empat dikerjakan (BUGS nomor 3 dan 4, tes sumber peta, pemeriksaan format). Dua dibiarkan: T32.2 dan T32.3 satu branch, dan angka format di tes sengaja ditulis terpisah supaya perubahan format ketahuan.

## 7. Keamanan
Daftar ikut di dalam APK, tidak diunduh. Berkas rusak tidak membuat crash. Tidak ada izin, jaringan, komponen, atau log koordinat baru.

## 8. Cara menguji
Unduh peta Jawa Barat, buka Buat rute, ketuk Jl. Raya Jatinangor di depan Unpad, lalu ketuk jalan yang sama ke arah Sumedang. Garisnya harus lurus di jalan itu.
