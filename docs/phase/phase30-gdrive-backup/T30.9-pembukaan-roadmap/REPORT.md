---
Phase: phase30-gdrive-backup
Status: done
Depends on: [T30.8](../T30.8-perbaikan-landing-page/REPORT.md)
Related: [T30.6](../T30.6-landing-page/REPORT.md), [T30.7](../T30.7-pratinjau-tautan/REPORT.md)
---

# Feature Report — T30.9: Pembukaan baru dan roadmap di landing page

**Tanggal:** 2026-12-30
**Branch:** `feature/T30.9-pembukaan-roadmap`, dicabang dari branch T30.8
**Status:** Tayang di situs dan diterima pemilik setelah dicoba di HP, 2026-12-30

## Ringkasan
Pembukaan situs diganti: pesepeda di latar biru, mendaki lalu meluncur, dengan angka km/h besar yang mengikuti tanjakan dan angin di seluruh layar pertama. Di bawahnya ada roadmap: satu titik per fase, checkpoint dan pit stop per rilis, lampu merah setelah fase yang sedang jalan, lalu garis finis dan tribun penonton. Gambar pratinjau tautan, gambar pratinjau GitHub, dan README ikut diperbarui. Kode app tidak disentuh, tidak ada dependency baru.

## Perubahan
| File | Isi |
|---|---|
| `site/opening.js`, `site/map.js` | Pembukaan baru, dan kode peta yang dipakai bersama (dulu di `scene.js`) |
| `site/page.html`, `site/scene.js`, `site/bike.js` | Pembukaan lama dilepas. Sepeda 3D untuk tur baru dimuat saat halaman digeser atau disentuh, atau sekitar 7 detik setelah halaman terbuka |
| `site/roadmap.json` | Kata-kata untuk pengunjung per fase dan per rilis |
| `site/roadmap.py`, `site/roadmap.js`, `site/stand.js` | Menyusun jalan, ketukan pada titik, dan tribun |
| `site/art/` | Sumber gambar pesepeda dan sepeda, supaya bisa dibuat ulang |
| `site/preview.mjs` | Memotret tiga gambar pratinjau sekaligus, menggantikan `preview.py` |
| `docs/brand/`, `README.md` | Banner dan gambar pratinjau GitHub baru, tautan dan bagian Roadmap |
| `gh-pages` | `index.html`, `og.jpg`, dan 14 gambar baru di `img/` |

## Merawat roadmap
Status fase dibaca dari `docs/core/06-ROADMAP.md`, tanggal rilis dari `docs/releases/`. `site/build.py` berhenti dengan pesan kalau:
- ada fase atau rilis baru yang belum punya kata-kata di `roadmap.json`;
- sebuah rilis menyebut fase yang belum selesai atau sudah dipakai rilis lain.

Fase 40 disembunyikan dengan `"hide": true` karena belum boleh dikoding (PRD §4.4). Fase 24 (batal) dan Fase 8 (digabung ke Fase 10) tidak ditampilkan. Roadmap di situs berubah setelah halaman dibangun ulang dan diunggah.

## Membuat ulang gambar
```
python3 site/art/jobs.py <folder kerja> && node site/art/render.mjs <folder kerja>
python3 site/art/pack.py <folder kerja> <checkout gh-pages>/img
node site/preview.mjs <checkout gh-pages>
```
Butuh Node, Brave (atau `BROWSER=<path>`), dan Pillow.

## Bukti uji (2026-12-30)
Mesin Brave tanpa jendela, halaman hasil `site/build.py` dari repo ini.

| Uji | Hasil |
|---|---|
| Lebar 360, 390, 768, 1024, 1440, 1920 px, Indonesia dan Inggris | Tidak ada error JavaScript, tidak ada geseran ke samping |
| Animasi dikurangi, tanpa WebGL | Pembukaan dan roadmap tetap tampil |
| Mengetuk titik fase | Titik yang diketuk tidak bergeser |
| GPU software, gambar per detik di pembukaan | 44 sampai 51 mulai detik ke-4 (pembukaan lama 1 sampai 5) |
| Prosesor diperlambat 6x | 56 sampai 60 mulai detik ke-4 |
| Data tiruan: rilis tanpa kata-kata, fase tanpa kata-kata | `roadmap.py` berhenti dengan pesan |
| Gambar dibuat ulang dari `site/art/` | Sama dengan yang di mockup, selisih rata-rata di bawah 1 dari 255 |
| https://ridecomp.ai.id setelah diunggah | Semua file sama dengan yang diuji |
| `og.jpg?v=3` diminta sebagai Facebook/Threads, WhatsApp, X, Telegram | 200, `image/jpeg`, 113 KB |

`./gradlew` tidak dijalankan karena tidak ada kode Kotlin yang berubah.

## Belum diuji
- Kelancaran di HP dengan angka. Pemilik mencobanya di HP sendiri dan menyatakan aman.
- Kartu pratinjau baru di aplikasi Threads dan WhatsApp yang sebenarnya.

## Yang perlu diketahui
- Dengan GPU software, scroll di antara roadmap dan bagian unduh kadang berhenti sampai 0,7 detik. Versi yang tayang sekarang juga begitu, sampai 0,4 detik.
- README di halaman depan GitHub diambil dari `main`, jadi baru berubah setelah `main` diperbarui lewat PR.

## Langkah pemilik
Unggah `docs/brand/RideComp-social-preview.png` di GitHub, Settings → Social preview.

## Mengembalikan versi sebelumnya
`git revert 2f23848b` di `gh-pages`, lalu push.
