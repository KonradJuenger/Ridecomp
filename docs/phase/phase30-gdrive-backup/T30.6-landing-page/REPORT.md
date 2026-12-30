---
Phase: phase30-gdrive-backup
Status: done
Depends on: [T30.5](../T30.5-domain-sendiri/REPORT.md)
Related: [Panduan Google Cloud](../PANDUAN-GOOGLE-CLOUD.md)
---

# Feature Report — T30.6: Landing page baru

**Tanggal:** 2026-12-30
**Branch:** `feature/T30.6-landing-page`
**Status:** Mockup diterima pemilik 2026-12-30, izin pasang diberikan di hari yang sama

## Ringkasan
https://ridecomp.ai.id/ sekarang berisi halaman yang mengajak orang mengunduh APK. Isinya: sepeda 3D, HP di setang dengan tampilan aplikasi, grafik tanjakan, ghost, peta offline, fitur, tanya jawab, catatan versi, dan cara pasang. Tersedia dalam bahasa Indonesia dan Inggris. Kode app tidak disentuh, tidak ada dependency baru.

## Letak file
| Tempat | Isi |
|---|---|
| `gh-pages` | Situs yang tayang |
| [`site/`](../../../../site) | Sumber halaman: `page.html` (teks dan gaya), `app.js` (bahasa, versi, catatan rilis), `bike.js` (mesin 3D), `scene.js` (adegan). Pembukaan dan roadmap: lihat [T30.9](../T30.9-pembukaan-roadmap/REPORT.md) |
| `.github/workflows/landing-page.yml` | Menulis ulang `releases.js` di `gh-pages` setiap ada rilis |

Mengubah halaman: edit di `site/`, jalankan `python3 site/build.py <folder checkout gh-pages>`, lalu push `gh-pages` setelah pemilik mengizinkan.

## Yang harus tetap ada di `gh-pages`
`CNAME`, `.nojekyll`, `google9307168e3a509132.html`, `privacy.html`, tag `google-site-verification`, deskripsi app, penjelasan akses Google Drive, dan link kebijakan privasi. Verifikasi merek Google membacanya.

## Tombol unduh dan catatan versi
Keduanya membaca `releases.js`. Halaman juga bertanya ke GitHub saat dibuka, jadi versi baru tetap muncul walau workflow belum jalan. GitHub membatasi 60 permintaan per jam per alamat IP; kalau ditolak, halaman memakai `releases.js`.

## Bukti uji (2026-12-30)
| Uji | Hasil |
|---|---|
| 16 file di `https://ridecomp.ai.id/` | Semua 200 |
| `http`, `www`, dan alamat `github.io` lama | Berakhir di `https://ridecomp.ai.id/` |
| APK 64-bit dan 32-bit dari tombol | 200, tipe file APK |
| Skenario rilis baru, gagal, dan data rusak | 18 dari 18 lulus |
| Keterbacaan, 1.322 teks di sembilan ukuran layar | Tidak ada di bawah batas. Dijalankan sebelum optimasi kecepatan; sesudahnya tiap adegan dibandingkan per piksel, beda rata-rata paling besar 0,18 dari 255 |
| Geser ke samping, 320 sampai 2560 px | Tidak ada |
| Tanpa WebGL dan dengan animasi dikurangi | Halaman tetap lengkap |
| Kecepatan di MacBook M1, resolusi penuh, tanpa batas 60 fps | 84 sampai 142 fps |
| Kecepatan di ukuran HP, prosesor diperlambat 6x | 60 gambar per detik |
| Pemindaian rahasia (gitleaks) | Bersih |

## Belum diuji
- HP Android sungguhan.
- Workflow di GitHub. Baru aktif setelah masuk `main` bersama rilis berikutnya. Periksa jalannya yang pertama.
- Link Threads dan TikTok belum dibuka.

## Mengembalikan halaman lama
`git revert 567c3cd1` di `gh-pages`, lalu push.
