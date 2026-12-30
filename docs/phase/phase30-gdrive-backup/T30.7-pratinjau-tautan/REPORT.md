---
Phase: phase30-gdrive-backup
Status: done
Depends on: [T30.6](../T30.6-landing-page/REPORT.md)
Related: [T10.23](../../phase10-beta-release/T10.23-persiapan-rilis/REPORT.md)
---

# Feature Report — T30.7: Pratinjau tautan dan gambar aplikasi

**Tanggal:** 2026-12-30
**Branch:** `feature/T30.7-pratinjau-tautan`
**Status:** Gambar disetujui pemilik 2026-12-30, situs sudah tayang

## Ringkasan
Pemilik mau membuat konten di Threads dan TikTok. Pratinjau lama hanya foto halaman depan: menu dan tombolnya kekecilan di kartu, dan memuat nomor versi. Penggantinya berisi logo, judul, "Gratis, tanpa iklan, tanpa akun", dan sepeda ([sebelum dan sesudah](hasil.webp)).

Gambar Buat rute, detail ride, dan Year in Ride diambil ulang dari APK 0.14.0, karena yang lama masih memakai tampilan sebelum Fase 35 sampai 41. Kode app tidak berubah.

## Perubahan
| Tempat | Isi |
|---|---|
| `gh-pages` | `og.jpg`, tiga gambar di `img/`, dan tag pratinjau (ukuran, teks alternatif, nama situs, bahasa) |
| `site/page.html` | Tag yang sama. `og.jpg?v=2` supaya aplikasi sosial mengambil gambar baru; naikkan angkanya setiap gambar diganti |
| `site/preview.py` | Membuat halaman untuk foto pratinjau. Diganti `site/preview.mjs` di [T30.9](../T30.9-pembukaan-roadmap/REPORT.md) |
| `docs/brand/` | Tiga gambar, banner README, dan gambar pratinjau GitHub 1280 × 640 |
| `README.md` | Tautan ke situs, keterangan gambar |
| Pengaturan repo GitHub | Alamat situs jadi https://ridecomp.ai.id |

## Cara gambar aplikasi dibuat
Emulator, APK 0.14.0 dari GitHub Releases, bahasa Inggris, peta dan data tanjakan DI Yogyakarta. Rutenya digambar di aplikasi. Data contohnya 127 ride: file backup diisi dengan skrip, lalu di-restore. Jam dan baterai di status bar memakai mode demo Android.

## Bukti uji
| Uji | Hasil |
|---|---|
| Gambar dan tag di https://ridecomp.ai.id | Sama dengan yang disetujui |
| `og.jpg` diminta sebagai Facebook/Threads, WhatsApp, X, Telegram | 200, `image/jpeg`, 170 KB |
| Halaman, privasi, file verifikasi Google, `releases.js` | 200, tag verifikasi masih ada |

Belum diuji: kartu di aplikasi Threads yang sebenarnya.

## Langkah pemilik
Unggah `docs/brand/RideComp-social-preview.png` di GitHub, Settings → Social preview. GitHub tidak menyediakan cara lain.

## Temuan
Label "Shortest" bisa tertutup nomor titik di Buat rute. Dicatat di [T41.4 BUGS](../../phase41-mesin-rute/T41.4-pilihan-rute/BUGS.md).
