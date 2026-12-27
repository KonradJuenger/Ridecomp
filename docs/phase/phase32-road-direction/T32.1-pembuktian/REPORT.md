---
Phase: phase32-road-direction
Status: done
Depends on: T27.0, T31.1
Related: D-261, D-266, D-288
---

# Laporan — T32.1: Pembuktian aturan arah jalan

**Tanggal:** 2026-12-27
**Branch:** `feature/T32.1-pembuktian-arah-jalan`
**Status:** Selesai. Sasaran tidak tercapai, pemilik memilih daftar koreksi dari OSM (D-288). Tidak ada kode aplikasi yang berubah.

## Ringkasan
Menebak arah dari bentuk jalan membetulkan Unpad, tetapi hanya 12% dari semua jalan terbalik di empat kota. Aturan ini tidak dipakai.

## Sumber kesalahan
Petak Jatinangor dibaca langsung dari build Protomaps `20261224` dan dibandingkan dengan paket Jawa Barat: isinya identik. Kesalahan sudah ada di build itu, bukan dari cara kita memotong peta.

## Hasil aturan
Daerah uji: 3 × 3 petak zoom 14 per kota, dibandingkan dengan OSM 2026-12-27. Potongan yang tidak bisa dicocokkan dengan pasti tidak dihitung. Daerahnya lebih luas dari ukuran awal di rencana, jadi angkanya berbeda.

| Kota | Satu arah yang dinilai | Terbalik | Dibetulkan (kosinus < -0,4) | Salah dibalik |
|---|---|---|---|---|
| Jatinangor | 31,2 km | 323 m | 217 m | 0 |
| Bandung | 196,1 km | 4.767 m | 1.090 m | 0 |
| Jakarta | 370,5 km | 8.747 m | 544 m | 26 m |
| Yogyakarta | 107,1 km | 1.103 m | 0 | 0 |
| **Jumlah** | **704,9 km** | **14.940 m (2,1%)** | **1.851 m (12%)** | **25 m** |

Batas tekukan lain (kosinus sudut di titik temu):

| Batas | Dibetulkan | Salah dibalik |
|---|---|---|
| < 0,3 | 2.814 m | 1.823 m |
| < 0 (seperti di rencana) | 2.429 m | 891 m |
| < -0,2 dan < -0,4 | 1.851 m | 25 m |
| < -0,6 | 1.035 m | 25 m |
| < -0,8 | 928 m | 12 m |
| < -0,9 | 662 m | 0 |

## Kenapa aturan ini tidak cukup
- Banyak jalan yang tergabung bertemu hampir lurus, jadi tidak ada tekukan yang bisa dikenali.
- Sebagian garis terbalik seluruhnya di dalam satu petak.
- Dua jalan masuk dan satu keluar adalah bentuk yang sah, dan sama persis dengan satu masuk dan dua keluar yang salah satunya terbalik. Petak peta tidak menyimpan pembedanya.

## Belum diuji
Rute di sekitar Unpad belum dihitung ulang dengan aturan ini. Yang terbukti baru ruas rusaknya ikut dibetulkan.

## Pilihan lanjutan
Daftar koreksi yang dihitung dari OSM: jumlah potongan terbalik per 9 petak adalah 3 (Jatinangor), 35 (Bandung), 61 (Jakarta), 15 (Yogyakarta). Datanya kecil dan bisa dikirim bersama aplikasi.
