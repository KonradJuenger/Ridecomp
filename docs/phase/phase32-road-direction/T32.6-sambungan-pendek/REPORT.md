---
Phase: phase32-road-direction
Status: review
Depends on: T32.5, T32.2
Related: T27.0-jalur-balik, T31.1, D-316, D-317
---

# Feature Report — T32.6: Sambungan jalan pendek yang hilang

**Tanggal:** 2026-12-28
**Branch:** `feature/T32.6-sambungan-pendek`
**Status:** Menunggu diterima pemilik

## 1. Ringkasan
Rute di Buat rute sering memutar atau jatuh ke garis lurus walau jalannya ada. Pemeriksaan T32.5 menemukan 949 dari 11.850 rute gagal (8%). Sesudah task ini tinggal 7 (0,06%), dan tidak ada lagi rute yang putus. Target di rencana adalah di bawah 2%.

**Penyebab utama.** Pembuat peta membuang jalan yang lebih pendek dari sekitar 6 m, misalnya jembatan kecil dan ujung jalan di dekat simpang. Bagi aplikasi jalannya jadi putus.

**Perbaikan.** Aplikasi membawa daftar 75.046 sambungan dari OpenStreetMap untuk semua provinsi. Pengguna tidak perlu mengunduh ulang peta. Berlaku untuk Buat rute dan jalur balik saat ride. Tidak ada perubahan tampilan.

Empat hal lain dibetulkan sekalian karena ditemukan saat melacak rute yang masih salah:
- Ujung jalan tidak lagi disambung ke jalan dalam jarak 3 m yang sebenarnya tidak bertemu. Batasnya sekarang 1,5 m.
- Kalau jembatannya jauh, aplikasi mencari sekali lagi sampai 3 km ke samping.
- Titik yang diketuk di simpang berlaku untuk semua jalan di simpang itu.
- Jalan yang membelok tepat di garis batas petak tidak putus lagi (sisa T32.5).

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/wayback/RoadLinks` (baru) | Membaca daftar sambungan, per petak saat dibutuhkan |
| Domain (`:core`) | `RoadPieces`, `RoadJoiner`, `RoadNetwork`, `WayBackConfig`, `RoadTiles` | Memasang sambungan, jarak sambung 1,5 m, titik di simpang, belokan di batas petak |
| Domain (`:core`) | `engine/planner/LegFinder`, `RoadArea`, `PlannerConfig` | Pencarian kedua yang lebih luas |
| Platform | `AndroidRoadTileSource` | Membuka `maps/road-links.bin`, sekali per proses. Ikut membuka peta provinsi sebelah |
| Aset | `app/src/main/assets/maps/road-links.bin` | 339.370 byte |
| Skrip | `scripts/maps/build-road-links`, `links.py` (baru), `oneway.py`, `route-samples` | Pembuat daftar dan aturannya |

## 3. Dependency baru
Tidak ada di aplikasi. Skrip di Mac memakai pyosmium (sudah dipakai T32.2) dan numpy (BSD-3).

## 4. Resource & siklus hidup
Daftar memakai 0,54 MB memori selama proses hidup, dibaca saat rute pertama dihitung. Tidak ada resource lain. Pencarian kedua melepas jalan yang lama sebelum memuat yang baru, dan tetap dibatasi 100.000 potong jalan (SEC-IN-01).

## 5. Pemeriksaan semua provinsi
11.850 rute yang sama dengan T32.5, mesin aplikasi, dan paket `maps-2026-12`.

| Ukuran | Sebelum | Sesudah |
|---|---|---|
| Lebih dari 50 m lebih panjang dari OSM | 849 | 7 |
| Tidak menemukan jalan | 100 | 0 |
| Lebih dari 50 m lebih pendek dari OSM | 106 | 78 |

Mesinnya disetel dengan rute itu, jadi diperiksa lagi dengan 11.850 rute acak baru (`--seed 2`): 4 lebih panjang, 0 putus, 86 lebih pendek.

- Tidak ada rute yang tadinya benar menjadi memutar atau putus.
- 19 rute yang tadinya benar sekarang lebih dari 50 m lebih pendek dari OSM. Penyebabnya sama dengan yang lain di kelompok itu.
- 78 rute yang lebih pendek sudah dilacak: 27 karena pembandingnya terbatas, 34 di jalan yang bersentuhan tapi tidak bertemu di data OSM, 15 di bundaran, 2 lain-lain.
- **Bundaran bisa dilewati melawan arah.** Ini masalah lama yang baru terlihat, belum dibetulkan ([BUGS](BUGS.md) nomor 7).

## 6. Hasil testing
- Unit test baru (Kotlin): 19 tes untuk sambungan yang hilang, sambungan satu arah, dua sambungan berurutan, ujung jembatan di tengah jalan, jembatan jauh, jalan memutar, terlalu banyak jalan, titik di simpang, belokan di batas petak, jalur balik, dan daftar yang rusak.
- Unit test baru (Python): 10 tes untuk aturan pembuat daftar.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Waktu memuat jalan (median di Mac, tanpa daftar → dengan daftar): Unpad 15,6 → 15,1 ms, Bandung 38,5 → 37,4 ms, Jakarta 39,7 → 39,9 ms, Yogyakarta 22,6 → 22,8 ms. Pencarian kedua 33 sampai 99 ms. Membaca daftar 6 ms, sekali.
- Ukuran APK release arm64: 16,9 MB (naik 0,34 MB), batasnya 20 MB.
- Emulator Android 17, **build release** dipasang di atas 0.13.1, peta Nusa Tenggara Barat diunduh dari aplikasi:

| Rute | Sebelum (hasil hitungan) | Di emulator | OSM |
|---|---|---|---|
| Gunungsari | garis lurus 0,72 km | 1,53 km | 1,54 km |
| Sandik ke selatan | 4,89 km | 2,24 km | 2,23 km |
| Lombok Utara, memutari lembah | garis lurus 2,86 km | 7,95 km | 7,93 km |

- Rute kedua: kembali ke awal 4,45 km, disimpan, lalu dibuka lagi dengan jarak yang sama. Rute ketiga muncul dalam sekitar 1 detik. Tidak ada crash.
- Daftar koreksi arah (T32.2) dibuat ulang dengan skrip yang berubah, hasilnya sama persis.
- Code review (level high): 8 catatan. Lima dibetulkan, tiga tidak dengan alasan ([BUGS](BUGS.md) nomor 11 sampai 17). Yang menyangkut perilaku punya tes yang gagal di kode lama. Pemeriksaan 11.850 rute diulang sesudahnya, hasilnya sama. Uji emulator dilakukan sebelum review.
- Belum diuji: HP fisik, dan jalur balik di emulator (hanya unit test).

![Tiga rute di Lombok yang dulu gagal](hasil.png)

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log koordinat baru. Daftar yang rusak dianggap kosong, jumlah petak dan sambungan diperiksa terhadap ukuran berkas. Data OSM sudah tercantum di atribusi peta (ODbL).

## 8. Penyimpangan
Rencana memperkirakan daftar 0,5 sampai 1 MB. Hasilnya 0,34 MB. Pencarian kedua, titik di simpang, dan jarak 1,5 m tidak ada di rencana. Ketiganya perlu untuk rute yang masih gagal.

## 9. Risiko & bug yang diketahui
- Daftar harus dibuat ulang setiap paket peta diperbarui, sama seperti koreksi arah. Langkahnya ada di `scripts/maps/README.md`.
- Rute yang sudah disimpan tidak berubah sampai titiknya diubah.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Unduh peta Jawa Barat, buka Buat rute, lalu ketuk dua titik di Bandung: dekat `-6.91260, 107.60293`, lalu `-6.92219, 107.60122`. Jaraknya harus sekitar 2,0 km. Di 0.13.1 sekitar 3,6 km.
