---
Phase: phase32-road-direction
Status: in-progress
Depends on: T32.3, T31.1
Related: T27.0-jalur-balik, D-315
---

# Feature Report — T32.5: Jalan putus di batas petak

**Tanggal:** 2026-12-28
**Branch:** `feature/T32.5-batas-petak`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Pengguna melaporkan rute di Gresik yang memutar dari titik 9 ke titik 10, padahal jalannya lurus (Jl Sitarda, Ruas Jalan Bolo - Pangkah Kulon).

**Penyebab.** Peta offline dibagi dalam petak, dan setiap petak menyederhanakan garis jalannya sendiri. Di batas petak dekat `-6.9237, 112.5439`, kedua bagian jalan itu berselisih 1,95 m. Aplikasi hanya menyambung sampai 1,2 m, jadi jalannya dianggap putus.

**Perbaikan.** Ujung jalan yang terpotong batas petak disambung ke ujung terdekat di petak sebelahnya, sampai 10 m. Syaratnya: tingkatnya sama (jembatan dengan jembatan), arahnya cocok, dan setiap ujung dipakai satu kali. Dua jalur jalan yang terpisah tetap terpisah.

Berlaku untuk Buat rute dan jalur balik saat ride. Tidak ada perubahan tampilan, dan peta tidak perlu diunduh ulang.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/wayback/TileEdges` (baru) | Mencari pasangan ujung jalan di batas petak |
| Domain (`:core`) | `RoadJoiner`, `RoadPieces`, `WayBackConfig` | Memakai pasangan itu, menandai ujung yang terpotong |
| Test (`:core`) | `RouteSamplesTest` (baru) | Menjalankan rute sampel dengan mesin aplikasi. Dilewati kalau datanya tidak ada |
| Skrip | `scripts/maps/route-samples` (baru) | Membuat rute acak per provinsi beserta panjangnya menurut OSM |

## 3. Dependency baru
Tidak ada di aplikasi. Skrip memakai pyosmium, sama dengan T32.2.

## 4. Resource & siklus hidup
Tidak ada resource baru. Jumlah ujung per kotak 10 m dibatasi 50 (SEC-IN-01).

## 5. Pemeriksaan semua provinsi
Setiap provinsi diperiksa otomatis: 50 sampai 300 rute acak per provinsi (300 di 28 provinsi), ditambah 500 rute di Jatinangor, Bandung, Jakarta, dan Yogyakarta. Total 11.850 rute, dihitung dengan mesin aplikasi dan paket `maps-2026-12`, lalu dibandingkan dengan OSM tanggal yang sama.

| Ukuran | Sebelum | Sesudah |
|---|---|---|
| Lebih dari 50 m lebih panjang dari OSM | 889 | 849 |
| Tidak menemukan jalan | 101 | 100 |
| Lebih dari 50 m lebih pendek dari OSM | 105 | 106 |

- 41 rute dari gagal menjadi benar, tidak ada yang sebaliknya. Yang membaik ada di 11 dari 42 daerah uji, terbanyak di Riau (10 rute).
- 150 rute menjadi lebih pendek. Lima bertambah 2 m karena garisnya sekarang tersambung penuh.
- Satu rute di Riau masuk ke "lebih pendek". Sambungan barunya tepat di jalan OSM. Jalan pintasnya ada di bagian lain dan sudah dipakai sebelum perbaikan ini (BUGS nomor 4).
- Jalan putus di batas petak (selisih 1,2 sampai 10 m) ada sekitar 8.600 di semua provinsi, dari 16 di Papua Tengah sampai 837 di Jawa Timur.
- Enam di antaranya menyambung jalan yang nama atau jenisnya berbeda. Semuanya dicek dan memang bertemu di OSM.

**Rute yang masih gagal** (949 rute) punya sebab lain, lihat [BUGS.md](BUGS.md). Yang terbesar adalah sambungan jalan pendek yang tidak ada di paket peta.

## 6. Hasil testing
- Unit test baru: ujung berselisih 0, 2, 5, dan 9 m tersambung; 14 m tidak; dua jalur terpisah tidak tersambung; petak di selatan dan di pojok; jalur balik melewati batas petak. Tiga di antaranya gagal di kode lama, sesuai harapan.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Rute yang dilaporkan, dengan mesin aplikasi dan paket Jawa Timur: titik 9 ke 10 dari tidak tersambung menjadi 1.586 m, arah sebaliknya juga 1.586 m.
- Waktu memuat jalan (median di Mac, lama → baru): Unpad 14,9 → 16,1 ms, Bandung 80,9 → 86,0 ms, Jakarta 68,1 → 60,5 ms, Yogyakarta 57,2 → 58,5 ms.
- Emulator Android 17, build debug, peta Jawa Timur diunduh dari aplikasi, di jalan yang dilaporkan: rute lurus 2,31 km, kembali ke awal 4,61 km, simpan, buka lagi, tambah titik (2,70 km), simpan lagi.
- Emulator, jalur balik: ride di rute lain lalu masuk 1,5 km ke Jl Bolo melewati titik putus. Aplikasi menunjukkan 1,49 km kembali lewat jalan yang sama. Tidak ada crash.
- Belum diuji: build release dan HP fisik.

![Rute lurus, kembali ke awal, dan jalur balik melewati titik putus](hasil.png)

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log koordinat baru. Paket peta yang rusak tetap ditangani batas yang ada. Titik rute milik pengguna tidak disimpan di repo.

## 8. Penyimpangan
Tidak ada.

## 9. Risiko & bug yang diketahui
Lihat [BUGS.md](BUGS.md). Rute yang sudah disimpan tidak berubah sampai titiknya diubah.

## 10. Cara menguji
Unduh peta Jawa Timur, buka Buat rute, lalu ketuk dua titik di Jl Sitarda, Gresik, di sebelah barat dan timur `-6.9237, 112.5439`. Garisnya harus lurus mengikuti jalan.
