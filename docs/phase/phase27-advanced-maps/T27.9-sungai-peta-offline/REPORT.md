---
Phase: phase27-advanced-maps
Status: in-progress
Depends on: T3.3, T41.8 (temuan no. 9)
Related: T27.4, T27.6
---

# Feature Report — T27.9: Sungai kecil tampil seperti danau di peta offline

**Tanggal:** 2026-12-29
**Branch:** `feature/T27.9-sungai-peta-offline`
**Status:** Menunggu persetujuan pemilik

## 1. Ringkasan
Di peta offline, sungai dan selokan kecil tampil sebagai bidang biru lebar, misalnya di tengah Bandung dan Yogyakarta. Sekarang sungai kecil jadi garis tipis. Danau, waduk, laut, dan sungai lebar tetap bidang.

Peta online tidak kena bug ini. Pengguna tidak perlu mengunduh ulang peta.

## 2. Penyebab
Bug ini ada sejak peta offline pertama (T3.3). Paket peta menyimpan sungai kecil sebagai garis di lapisan `water`, bersama danau dan laut yang berupa bidang. Aplikasi mewarnai semuanya sebagai bidang. MapLibre lalu menghubungkan ujung-ujung garis sungai dan mengisi bagian tengahnya.

Isi paket pada zoom 14:

| Paket | Sungai | Anak sungai | Kanal |
|---|---|---|---|
| DI Yogyakarta | 988 garis | 738 garis | 287 garis |
| Kalimantan Timur | 9.226 garis | 3.220 garis | 214 garis |

Lapisan daratan (`earth`) juga berisi garis tebing dengan masalah yang sama. Sekalian diperbaiki.

## 3. Perubahan per lapisan
| Lapisan | File | Isi |
|---|---|---|
| `:ui-common` | `OfflineMapStyle` | Daratan dan air hanya mengisi bidang. Lapisan garis baru untuk sungai kecil, lebarnya ikut zoom |

## 4. Dependency, resource, keamanan
Tidak ada dependency, izin, jaringan, atau resource baru. Satu lapisan gambar tambahan per paket peta.

## 5. Hasil testing
- Unit test baru: `T27_9 - rivers of an offline map are lines and never filled`. Gagal sebelum perbaikan, lolos sesudahnya.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL, 2026-12-29.
- Uji emulator dengan build release dan peta online dimatikan, di paket Jawa Barat:

| Yang diuji | Hasil |
|---|---|
| Bandung di empat tingkat zoom, versi lama dan baru di tempat yang sama | Bidang biru palsu hilang |
| Waduk Saguling, tema gelap dan terang | Utuh |
| Pantai Pangandaran | Laut dan garis pantai utuh |
| Sungai Cikapundung, tema terang | Garis tipis, terlihat jelas |
| Log | Tidak ada crash |

- Belum diuji: HP asli dan provinsi lain di layar. Aturannya sama untuk semua paket.

Kiri ke kanan: Bandung versi lama, Bandung versi baru, Waduk Saguling, Bandung tema terang.

![Hasil](hasil.png)

## 6. Risiko & bug yang diketahui
- Di tema gelap, garis sungai kecil samar karena warna airnya memang gelap. Jalan jadi lebih mudah dibaca, jadi dibiarkan.

## 7. Cara menguji
Setelan > Peta > matikan peta online. Buka Buat rute di kota yang petanya sudah diunduh, lalu perkecil peta beberapa kali.
