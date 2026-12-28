---
Phase: phase32-road-direction
Status: review
Depends on: T32.6, T32.3
Related: T32.2-daftar-koreksi, D-288, D-318
---

# Feature Report — T32.7: Arah bundaran

**Tanggal:** 2026-12-28
**Branch:** `feature/T32.7-arah-bundaran`
**Status:** Menunggu diterima pemilik

## 1. Ringkasan
Rute bisa memotong bundaran melawan arah. Sekarang tidak lagi, di Buat rute maupun jalur balik saat ride.

**Penyebab.** Di OpenStreetMap, bundaran sudah pasti satu arah walau tidak ditandai. Pembuat peta hanya meneruskan tanda yang ada, jadi 2.651 bundaran tergambar sebagai jalan dua arah.

**Perbaikan.** Arah bundaran masuk ke daftar koreksi arah yang sudah ada di aplikasi (T32.2). Pengguna tidak perlu mengunduh ulang peta, dan tidak ada perubahan tampilan.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `engine/wayback/DirectionFixes` | Dua tanda baru: garisnya dua arah di peta, dan arah yang benar |
| Domain (`:core`) | `engine/wayback/RoadTile` | Bagian garis yang bundaran jadi satu arah, sisanya tetap dua arah |
| Aset | `app/src/main/assets/maps/oneway-fixes.bin` | 15.776 → 32.523 byte |
| Skrip | `scripts/maps/build-oneway-fixes`, `oneway.py` | Mencari bundaran tanpa tanda dan memotongnya dari garis yang tersambung |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Daftarnya tetap dibaca sekali per proses.

## 5. Pemeriksaan semua provinsi
**Per bundaran.** Dari 2.651 bundaran, 2.646 tergambar di paket peta. Semuanya sekarang satu arah dengan arah yang sama seperti OSM. 1.907 koreksi arah yang lama tidak berubah.

**Per rute.** Rute, mesin, dan paket yang sama dengan T32.6:

| Ukuran | 11.850 rute T32.6 | 11.850 rute acak (`--seed 2`) |
|---|---|---|
| Rute terlalu pendek yang melawan arah | 15 → 0 | 30 → 0 |
| Lebih dari 50 m lebih pendek dari OSM | 78 → 63 | 86 → 57 |
| Lebih dari 50 m lebih panjang dari OSM | 7 → 7 | 4 → 4 |
| Tidak menemukan jalan | 0 → 0 | 0 → 0 |

- 360 rute jadi lebih panjang karena sekarang mengitari bundaran. Tidak ada yang jadi lebih dari 50 m di atas OSM.
- 120 rute yang masih lebih pendek sudah dilacak: 63 karena pembandingnya terbatas, 55 di jalan yang bersentuhan tapi tidak bertemu di data OSM, 2 lain-lain. Alasannya sama dengan T32.6 ([BUGS](../T32.6-sambungan-pendek/BUGS.md) nomor 8 dan 9).

## 6. Hasil testing
- Unit test baru: 2 di Kotlin (1 tes baru, 1 diperluas untuk format berkas), 5 di Python.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Ukuran APK release arm64: 16,9 MB (naik 17 KB), batasnya 20 MB.
- Emulator Android 17, **build release** dipasang di atas 0.13.1, peta Bengkulu diunduh dari aplikasi:

| Rute | Sebelum (hasil hitungan) | Di emulator |
|---|---|---|
| Putar balik di bundaran Jalan Adam Malik | 1,50 km | 1,55 km, masuk dari selatan, keluar di utara |
| Ke sisi barat bundaran Puri | sekitar 1,41 km lewat sisi barat | 1,46 km, memutar lewat timur dan selatan |

- Rute ke bundaran Puri: kembali ke awal 2,87 km, disimpan, lalu dibuka lagi dengan jarak yang sama. Tidak ada crash.
- Belum diuji: HP fisik, dan jalur balik saat ride di emulator. Jalur balik memakai pembaca jalan yang sama.

![Dua bundaran di Bengkulu, dilewati searah jarum jam](hasil.png)

## 7. Keamanan
Tidak ada izin, komponen, jaringan, atau log baru. Daftar yang rusak tetap dianggap kosong. Data OSM sudah tercantum di atribusi peta (ODbL).

## 8. Penyimpangan
Rencana menyebut daftar baru seperti T32.6. Hasilnya menumpang di daftar koreksi arah yang sudah ada, jadi tidak ada berkas baru.

## 9. Risiko & bug yang diketahui
- Daftar harus dibuat ulang setiap paket peta diperbarui, sama seperti sebelumnya (`scripts/maps/README.md`).
- Rute yang sudah disimpan tidak berubah sampai titiknya diubah.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Unduh peta Bengkulu, buka Buat rute, lalu ketuk dua titik: dekat `-3.87311, 102.31719`, lalu sisi barat bundaran di `-3.88240, 102.31890`. Garisnya harus memutar lewat sisi timur dan selatan bundaran, sekitar 1,46 km. Di 0.13.1 garisnya langsung lewat sisi barat.
