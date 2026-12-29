---
Phase: phase41-mesin-rute
Status: in-progress
Depends on: T41.4
Related: T41.1, T41.2, T41.7, T41.9, T27.0, T32.2, D-331
---

# Feature Report — T41.5: Uji menyeluruh

**Tanggal:** 2026-12-30
**Branch:** `feature/T41.5-uji-menyeluruh`
**Status:** Menunggu diterima pemilik

## 1. Ringkasan
Mesin rute diukur ulang di 29.810 rute sampel dan aplikasinya diuji di emulator dengan build release. Tidak ada crash. Satu sasaran fase tidak tercapai, yaitu jarak lewat setapak (bagian 5).

Pengukuran ini menemukan rute yang melawan arah di lima tempat, sampai 236 m. Sudah diperbaiki. Lima temuan tampilan dan panduan juga diperbaiki, satu temuan lama di layar ride dicatat saja.

Panduan di aplikasi punya topik baru "Buat rute sendiri", dalam bahasa Indonesia dan Inggris.

![Hasil](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Skrip | `scripts/maps/oneway.py` | Garis satu arah yang melewati titik yang sama dua kali dipotong di titik itu (D-331) |
| Aset (`:app`) | `maps/oneway-fixes.bin` | 4.564 koreksi, bertambah 7. 32.634 byte, tadinya 32.587 |
| Domain (`:core`) | `GuideModels` | Topik `CREATE_ROUTE`. Tips tab Rute menuju ke sana |
| Presentation (`:feature-settings`) | `GuideUi`, `strings.xml` | Isi topik dan teks tips yang lebih pendek |
| Presentation (`:feature-routes`) | `RoutesScreen` | Tombol mendapat tempat lebih dulu, kartu tips bisa digulir |
| Presentation (`:ui-common`) | `ClimbChart` | Angka yang akan bertumpuk tidak ditulis. Grafik lebih tinggi untuk huruf besar |
| Dokumen | `README.md`, `11-SECURITY-RULES.md`, `13-UI-SCREENS.md` | Pilihan rute disebut |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru.

## 5. Sasaran fase
| Ukuran | Sasaran | Hasil |
|---|---|---|
| Jarak lewat setapak, jalan ladang, dan trotoar | Turun paling sedikit setengah | **Tidak tercapai:** turun 44% dan 47%. Tanpa rute yang titik awal atau akhirnya di setapak: turun 77% dan 80%. Sudah dilaporkan di [T41.1](../T41.1-jenis-jalan-belokan/REPORT.md) |
| Belokan per km | Turun | 3,15 jadi 2,43 (set 1), 3,14 jadi 2,39 (set 2) |
| Jarak lewat jalan nasional | Tidak naik | 11,9% jadi 10,1% (set 1), 11,6% jadi 9,6% (set 2) |
| Rute yang putus dibanding Terpendek | 0 | 0, untuk kelima gaya |
| Rute yang melawan arah | 0 | 182 hasil di lima tempat, jadi 0 setelah diperbaiki |
| Potongan yang melewati batas 20% + 100 m | 0 | 0, untuk kelima gaya |
| Waktu satu potongan 5 km | Paling lama 2 kali sebelumnya | Tercapai di T41.1. Sekarang 214 ms di Jakarta, ditambah 101 ms untuk rute lain |
| Memori | Muat di 48 MB | Muat di 40 MB, termasuk semua pilihan rute, dengan hasil yang sama. Di 32 MB kehabisan memori |

Rute Seimbang dan tanjakannya sama persis dengan hasil task sebelumnya di semua 29.810 rute. Untuk gaya lain ada beda di 81 baris hasil dari dua set pendek, karena bergantung pada jalan yang sudah ada di memori ([T41.7](../T41.7-alasan-memutar/BUGS.md) nomor 4). Dari memori kosong hasilnya sama.

Setelah daftar koreksi arah berubah, yang diukur ulang hanya 472 rute di sekitar tujuh jalan yang dikoreksi, dengan kelima gaya. Tidak ada yang jadi putus, dan jaraknya berubah antara −151 dan +245 m. Set lengkap tidak diulang, karena jalan di tempat lain tidak berubah.

Waktu terlama di emulator: 2,8 detik untuk mencari rute lain di 20 titik yang masing-masing berjarak 5 km di Jakarta. Rute utamanya tampil dulu dalam 2,5 detik.

## 6. Hasil testing
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL. 1.597 tes, 0 gagal. APK arm64 16.970.964 byte.
- Tes skrip peta: 31, semua lulus.
- Emulator Android 17, build release, DI Yogyakarta:

| Yang diuji | Hasil |
|---|---|
| Pembaruan dari 0.13.1 | Rute lama tetap 3,47 km dan 16 m. Di Ubah rute, Terpendek terpilih |
| Rute baru, pilih, simpan | Angka di tab, layar simpan, dan daftar sama |
| Kartu "memutar" | Lewat jalan lurus (2,63 jadi 0,57 km), Garis lurus, dan Urungkan benar |
| Titik di laut, titik terlalu jauh | Garis lurus dengan alasannya |
| 22 titik | Di atas 20 titik tersisa Seimbang dan pilihan yang dipakai. Urungkan mengembalikan tab ketiga |
| Backup, hapus data, pulihkan | Kedua rute kembali. Jalan kecil tetap terpilih |
| Jalur balik saat ride | Garis putus-putus lewat jalan. Angkanya bisa kurang, lihat [BUGS](BUGS.md) nomor 7 |
| Panduan dan tips | Dua bahasa terbaca. "Pelajari" membuka topik yang benar |
| 320 dp dengan huruf 200%, layar mendatar | Tips, tombol, dan grafik terbaca setelah diperbaiki |
| Log | Tidak ada crash atau ANR, tidak ada koordinat |

- Kasus 1–7 dan 9–13 di [rencana](../PHASE-PLAN.md) punya unit test atau sudah diuji di emulator pada task sebelumnya. Kasus 1–7 tidak diulang satu per satu di emulator.
- Belum diuji: HP fisik, backup Google Drive.

## 7. Keamanan (akhir fase)
| Pemeriksaan | Hasil |
|---|---|
| CVE dengan `osv-scanner` | Tidak ada High/Critical. Tiga library alat build punya temuan sedang (tertinggi 6,5): `commons-lang3`, `logback-core`, `httpclient`. Ketiganya tidak masuk APK |
| CVE dengan `dependencyCheckAggregate` | **Gagal jalan:** server CISA menjawab 403 |
| Dependency | Tidak berubah sejak rilis 0.13.1 |
| Lisensi | `generateLicenseReport` berhasil |
| Rahasia di commit | `gitleaks`: 108 commit, tidak ada temuan |
| Manifest release | Fase 41 tidak menambah izin. Komponen ter-export tetap 4 |
| Threat model | Baris Buat rute diperbarui |
| MobSF dan pembaruan dependency | **Belum dijalankan.** Alatnya tidak terpasang. Wajib sebelum rilis |

## 8. Penyimpangan
- Perbaikan arah jalan ditambahkan ke task ini setelah pengukuran menunjukkan dampaknya (D-331).
- Mengisi tanjakan rute lama tidak dikerjakan, karena mengubah rute yang sudah tersimpan.

## 9. Risiko & bug yang diketahui
- Rute lama tanpa data tanjakan tetap berbunyi "tidak punya data elevasi" ([T41.2](../T41.2-tanjakan/BUGS.md) nomor 6). Jalan keluarnya: Ubah rute, lalu Simpan.
- Angka jalur balik saat ride bisa kurang sampai 40 m ([BUGS](BUGS.md) nomor 7).
- Delapan garis satu arah di peta tidak bisa dikoreksi otomatis dan dibiarkan.
- Peta rute layar penuh kecil di layar mendatar ([T41.8](../T41.8-panel-geser/BUGS.md) nomor 10).

## 10. Cara menguji
Buka tab Rute, tekan "Pelajari" di kartu tips, dan ikuti langkahnya. Untuk arah jalan, unduh peta Kepulauan Bangka Belitung dan buat rute di sekitar `-2.12791, 106.08965` (Pangkalpinang).
