---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: -
Related: T34.4, T34.6
---

# Laporan — T34.2: Data kartu

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.2-data-kartu`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
Data untuk desain baru sudah tersedia di `:core`. Belum ada perubahan tampilan.

## Perubahan
| Bagian | Isi |
|---|---|
| `ShareSplits` | Semua split tanpa batas 20 km, per km dan per mil, dengan waktu bergerak dan beda tinggi. Dikelompokkan otomatis (1, 2, 5, 10, 20 km, dan seterusnya) supaya muat. |
| `ShareCardLine.paced` | Kecepatan di tiap titik rute, dihaluskan 15 detik ke dua arah. Garis dibatasi 1.000 titik. |
| `ShareRecord` | Rekor yang paling banyak membaik beserta nilai lamanya. Ride pertama tidak dianggap memecahkan rekor. |
| `ShareCardDetails.elevation` | Profil ketinggian sekarang mengikuti jarak. Sebelumnya mengikuti waktu, jadi tanjakan pelan terlihat terlalu lebar. |

## Test
8 test baru di `ShareRideDataTest` dan `LoadShareCardUseCaseTest`, semuanya gagal dulu sebelum kodenya ada. Ride 60 km dan 1.234 km diuji (kasus 2 di rencana). Warna kecepatan ikut terpotong 500 m awal dan akhir (kasus 5).

`./gradlew ktlintCheck detekt test`: BUILD SUCCESSFUL.

## Catatan
Merge T34.1 sempat membawa satu baris test yang terlalu panjang menurut detekt. Diperbaiki di sini.

## Keamanan
Tidak ada input luar, izin, atau dependency baru. Koordinat tetap tidak masuk ke gambar.
