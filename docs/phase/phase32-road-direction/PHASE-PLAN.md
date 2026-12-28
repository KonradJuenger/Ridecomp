# Rencana Fase 32 — Perbaikan arah jalan satu arah

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 32 — Perbaikan arah jalan satu arah

**Hasil/tujuan:** Rute buatan sendiri dan jalur balik tidak lagi memutar atau melawan arus karena arah jalan yang terbalik di paket peta. Pengguna tidak perlu mengunduh ulang peta.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai (0/4), rencana disetujui pemilik 2026-12-27.

**Terkait:** [Fase 31](../phase31-route-builder/PHASE-PLAN.md) (Buat rute, kasus 5: jalan satu arah dipatuhi) dan [T27.0](../phase27-advanced-maps/T27.0-jalur-balik/REPORT.md) (jalur balik). Keduanya memakai pembaca jalan yang sama.

## Laporan pengguna
Rute dari Unpad ke arah Sumedang di Jl. Ir. Soekarno, Jatinangor, memutar lewat jalan lain. Arah sebaliknya, Sumedang ke Bandung, aman.

## Penyebab
- Jalur ke timur bercabang di sekitar `-6.93172, 107.77624`: satu lurus ke Sumedang (way OSM 183178893), satu putar balik (183178887). Di OSM arah keduanya benar, sama-sama keluar dari titik itu.
- Di paket `maps-2026-12`, kedua cabang tersambung jadi satu garis satu arah. Satu garis hanya punya satu arah, jadi cabang lurus sepanjang ±95 m terbaca melawan arah.
- `RoadTile` membaca arah itu apa adanya. Pencari jalan menganggap jalan ke timur buntu, lalu memutar.
- Penggabungan terjadi di build Protomaps yang kita potong. Terbukti di T32.1.

## Hasil ukur awal (2026-12-27)
Pencari jalan aplikasi dijalankan dengan paket Jawa Barat asli, dibandingkan dengan data OSM hari itu.

| Ukuran | Hasil |
|---|---|
| Rute lebih panjang >50 m dari hitungan OSM, sekitar Unpad | 48 dari 500 pasang titik, terburuk +1,2 km |
| Dari 48 itu, yang seharusnya lewat ruas rusak | 46 |
| Jalan satu arah terbalik, sekitar Unpad | 276 m dari 13,8 km (2%) |
| Jalan satu arah terbalik, pusat Bandung | 2,7 km dari 67 km (4%), 33 ruas |

## Cara memperbaiki
Pilihan pemilik 2026-12-27: yang paling akurat (D-288). Arah diambil dari data OSM asli, tidak ditebak.

1. Skrip di Mac membaca semua paket peta dan data OSM Indonesia dari tanggal yang sama, lalu mencatat setiap ruas yang arahnya terbalik.
2. Daftarnya dikemas jadi satu berkas kecil di dalam APK.
3. Aplikasi membalik ruas itu saat membaca jalan. Berlaku untuk Buat rute dan jalur balik.

Setiap catatan berisi petak, titik awal, jumlah ruas, dan titik akhir **menurut urutan yang salah**. Kalau paket peta di HP lebih lama atau lebih baru dan urutannya sudah benar, catatan itu tidak cocok dan tidak melakukan apa-apa.

| Alternatif | Kenapa tidak dipilih |
|---|---|
| Menebak dari bentuk jalan | Diuji di [T32.1](T32.1-pembuktian/REPORT.md): hanya 12% yang dibetulkan. |
| Bangun ulang paket peta | Semua provinsi harus diunggah dan diunduh ulang. |
| Boleh melawan arah dengan penalti | Bisa mengarahkan pesepeda melawan arus di jalan raya. |

## Daftar task
- [x] T32.1 Pembuktian aturan menebak dari bentuk jalan. Hasil: tidak cukup, diganti daftar koreksi.
- [x] T32.2 Skrip pembuat daftar koreksi (`scripts/maps`), dijalankan untuk 38 provinsi.
- [x] T32.3 Pasang daftar koreksi di aplikasi, tes ditulis lebih dulu.
- [x] T32.4 Uji menyeluruh: ulangi semua pengukuran, cek di emulator dengan build release, laporan, dan catatan rilis.
- [x] T32.5 Jalan putus di batas petak (laporan pengguna 2026-12-28), beserta pemeriksa otomatis 38 provinsi.
- [x] T32.6 Sambungan jalan pendek yang hilang dari paket peta.
- [ ] T32.7 Arah bundaran yang tidak ditandai satu arah di paket peta. Rencana disetujui pemilik 2026-12-28.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Unpad ke Sumedang lewat Jl. Ir. Soekarno | Lurus, tanpa memutar. |
| 2 | Sumedang ke Bandung di tempat yang sama | Tidak berubah. |
| 3 | Hanya sebagian garis yang terbalik | Bagian itu saja yang dibalik, sambungannya tetap utuh. |
| 4 | Seluruh garis terbalik | Seluruhnya dibalik. |
| 5 | Garis melewati titik yang sama dua kali (bundaran) | Ruas yang dimaksud saja yang dibalik. |
| 6 | Paket peta dari build lain, arahnya sudah benar | Tidak berubah. |
| 7 | Arah di OSM tidak bisa dipastikan | Tidak dicatat, arahnya dibiarkan. |
| 8 | Berkas koreksi hilang atau rusak | Aplikasi tetap jalan seperti sebelum ada koreksi. |
| 9 | Rute lama yang sudah disimpan | Garisnya tidak berubah sampai pengguna mengubah titiknya. |

## Sasaran
| Ukuran | Sekarang | Sasaran |
|---|---|---|
| Rute memutar di sekitar Unpad | 48 dari 500 | paling banyak 5 |
| Jalan satu arah terbalik di 4 kota uji (T32.1) | 14,9 km | paling banyak 1,5 km |
| Jalan yang benar lalu jadi terbalik | – | 0, setiap temuan dicek satu per satu |
| Waktu memuat jalan | angka T31.1 | naik paling banyak 10% |
| Tambahan ukuran APK | – | paling banyak 500 KB |

## Risiko
- **Salah membalik lebih berbahaya daripada tidak membalik**, karena bisa mengarahkan orang melawan arus. Kalau ragu, arah dibiarkan.
- **Daftar harus dibuat ulang setiap paket peta diperbarui.** Kalau lupa, ruas terbalik yang baru tidak ikut dibetulkan. Langkahnya ditulis di `scripts/maps/README.md`.
- **Kesalahan di OSM sendiri** tidak bisa dibetulkan dari sini.

## Di luar lingkup
Membuat ulang paket peta, perubahan tampilan, dependency aplikasi baru, dan perubahan database.

## DoD
- Semua kasus di atas punya unit test atau bukti uji, dicatat per nomor di laporan task.
- Sasaran tercapai dan angkanya tercatat.
- `./gradlew ktlintCheck detekt lint test koverVerify` lulus.
