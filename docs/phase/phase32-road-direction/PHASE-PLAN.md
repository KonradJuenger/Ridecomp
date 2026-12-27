# Rencana Fase 32 — Perbaikan arah jalan satu arah

Status & checklist: [STATUS.md](STATUS.md) · Indeks: [../../MEMORY.md](../../MEMORY.md)

**Judul di roadmap:** Fase 32 — Perbaikan arah jalan satu arah

**Hasil/tujuan:** Rute buatan sendiri dan jalur balik tidak lagi memutar atau melawan arus karena arah jalan yang terbalik di paket peta. Pengguna tidak perlu mengunduh ulang peta.
**Status saat dokumen ini dibuat:** ⬜ Belum mulai (0/3), rencana disetujui pemilik 2026-12-27.

**Terkait:** [Fase 31](../phase31-route-builder/PHASE-PLAN.md) (Buat rute, kasus 5: jalan satu arah dipatuhi) dan [T27.0](../phase27-advanced-maps/T27.0-jalur-balik/REPORT.md) (jalur balik). Keduanya memakai pembaca jalan yang sama.

## Laporan pengguna
Rute dari Unpad ke arah Sumedang di Jl. Ir. Soekarno, Jatinangor, memutar lewat jalan lain. Arah sebaliknya, Sumedang ke Bandung, aman.

## Penyebab
- Jalur ke timur bercabang di sekitar `-6.93172, 107.77624`: satu lurus ke Sumedang (way OSM 183178893), satu putar balik (183178887). Di OSM arah keduanya benar, sama-sama keluar dari titik itu.
- Di paket `maps-2026-12`, kedua cabang tersambung jadi satu garis satu arah. Satu garis hanya punya satu arah, jadi cabang lurus sepanjang ±95 m terbaca melawan arah.
- `RoadTile` membaca arah itu apa adanya. Pencari jalan menganggap jalan ke timur buntu, lalu memutar.
- Dugaan: penggabungan terjadi di build Protomaps yang kita potong. Belum dicek di berkas sumbernya (T32.1).

## Hasil ukur awal (2026-12-27)
Pencari jalan aplikasi dijalankan dengan paket Jawa Barat asli, dibandingkan dengan data OSM hari itu.

| Ukuran | Hasil |
|---|---|
| Rute lebih panjang >50 m dari hitungan OSM, sekitar Unpad | 48 dari 500 pasang titik, terburuk +1,2 km |
| Dari 48 itu, yang seharusnya lewat ruas rusak | 46 |
| Jalan satu arah terbalik, sekitar Unpad | 276 m dari 13,8 km (2%) |
| Jalan satu arah terbalik, pusat Bandung | 2,7 km dari 67 km (4%), 33 ruas |

## Cara memperbaiki
Aturan di `:core`, sebelum jaringan jalan disusun:
1. Cari garis satu arah yang menekuk tajam tepat di titik temu dengan jalan satu arah lain.
2. Jalan lain itu masuk ke titik tersebut: kedua sisi garis seharusnya keluar, jadi sisi yang terbaca masuk dibalik.
3. Jalan lain itu keluar dari titik tersebut: kedua sisi seharusnya masuk, jadi sisi yang terbaca keluar dibalik.
4. Selain itu, arahnya dibiarkan.

| Alternatif | Kenapa tidak dipilih |
|---|---|
| Bangun data jalan sendiri dari OSM | Paling akurat, tetapi kerjanya jauh lebih besar dan paket semua provinsi harus diunggah dan diunduh ulang. Dinilai lagi kalau hasil T32.1 kurang. |
| Boleh melawan arah dengan penalti | Bisa mengarahkan pesepeda melawan arus di jalan raya. |

## Daftar task
- [ ] T32.1 Pembuktian aturan dan pengukuran, belum masuk aplikasi.
  - Cek berkas sumber Protomaps: apakah garisnya sudah tergabung di sana.
  - Coba aturan di Jatinangor, pusat Bandung, Jakarta, dan Yogyakarta. Hitung ruas yang dibetulkan, yang tetap terbalik, dan yang salah dibalik.
  - **Gerbang:** hasil dilaporkan ke pemilik. Lanjut ke T32.2 hanya kalau sasaran di bawah tercapai.
- [ ] T32.2 Pasang aturan di `:core`, tes ditulis lebih dulu. Berlaku untuk Buat rute dan jalur balik.
- [ ] T32.3 Uji menyeluruh: ulangi semua pengukuran, cek di emulator dengan build release, laporan, dan catatan rilis.

## Kasus yang harus benar
| # | Kasus | Yang terjadi |
|---|---|---|
| 1 | Unpad ke Sumedang lewat Jl. Ir. Soekarno | Lurus, tanpa memutar. |
| 2 | Sumedang ke Bandung di tempat yang sama | Tidak berubah. |
| 3 | Satu jalan bercabang dua, cabangnya tergabung | Kedua cabang keluar dari titik cabang. |
| 4 | Dua jalan bertemu jadi satu, keduanya tergabung | Keduanya masuk ke titik temu. |
| 5 | Putaran balik yang arahnya sudah benar | Tidak berubah. |
| 6 | Tikungan tajam tanpa jalan lain di titik itu | Tidak berubah. |
| 7 | Jalan lain di titik itu dua arah, atau ada yang masuk dan ada yang keluar | Tidak berubah, karena tidak bisa dipastikan. |
| 8 | Jembatan atau terowongan melintas di titik yang sama | Tidak dihitung sebagai titik temu. |
| 9 | Titik cabang di tepi petak peta | Hasilnya sama di kedua petak, atau dibiarkan. |
| 10 | Peta rusak | Tidak crash, batas ukuran yang ada tetap berlaku. |
| 11 | Rute lama yang sudah disimpan | Garisnya tidak berubah sampai pengguna mengubah titiknya. |

## Sasaran
| Ukuran | Sekarang | Sasaran |
|---|---|---|
| Rute memutar di sekitar Unpad | 48 dari 500 | paling banyak 5 |
| Jalan satu arah terbalik, pusat Bandung | 2,7 km | turun paling sedikit setengahnya |
| Jalan yang benar lalu jadi terbalik, semua daerah uji | – | 0 |
| Waktu memuat jalan | angka T31.1 | naik paling banyak 10% |

## Risiko
- **Aturan ini menebak dari bentuk jalan.** Sebagian ruas bisa tetap terbalik. Karena itu dibuktikan dulu di T32.1.
- **Salah membalik lebih berbahaya daripada tidak membalik**, karena bisa mengarahkan orang melawan arus. Kalau ragu, arah dibiarkan.
- **OSM bisa berubah** setelah paket dibuat (2026-12-24). Selisih kecil dicek satu per satu.

## Di luar lingkup
Membuat ulang paket peta, perubahan tampilan, dependency baru, dan perubahan database.

## DoD
- Semua kasus di atas punya unit test atau bukti uji, dicatat per nomor di laporan task.
- Sasaran tercapai dan angkanya tercatat.
- `./gradlew ktlintCheck detekt lint test koverVerify` lulus.
