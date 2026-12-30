---
Phase: phase30-gdrive-backup
Status: done
Depends on: [T30.6](../T30.6-landing-page/REPORT.md)
Related: [T30.7](../T30.7-pratinjau-tautan/REPORT.md), [T30.9](../T30.9-pembukaan-roadmap/REPORT.md) (mengganti pembukaannya)
---

# Feature Report — T30.8: Perbaikan landing page di HP

**Tanggal:** 2026-12-30
**Branch:** `feature/T30.8-perbaikan-landing-page`
**Status:** Tayang di situs dan diterima pemilik setelah dicoba di HP, 2026-12-30

## Ringkasan
Pemilik melaporkan empat hal: gambar HP muncul duluan saat halaman dibuka, teks menyatu di mode gelap, scroll harus berkali-kali, dan pembukaan terasa lag. Pemilik juga minta tombol bahasa jadi toggle, Inggris di kiri dan Indonesia di kanan. Rincian tiap bug di [BUGS](BUGS.md). Kode app tidak disentuh, tidak ada dependency baru.

## Perubahan
| File | Isi |
|---|---|
| `site/page.html` | Tema terang dikunci, gambar HP tersembunyi sampai siap, langkah tur 60% layar di HP, area geser grafik hanya di sepeda (layar sentuh), toggle bahasa |
| `site/scene.js` | Langkah tur dihitung dari tinggi aslinya, teks yang pudar tidak menerima ketukan, penyesuaian kelancaran berdasarkan waktu, gambar Merapi dibuka di luar thread utama |
| `site/bike.js` | Shader dikompilasi bersamaan; adegan dimulai setelah siap |
| `site/app.js` | Label toggle bahasa |

## Bukti uji (2026-12-30)
Mesin Brave 159 tanpa jendela, layar 390 × 844 kecuali disebut lain.

| Uji | Sebelum | Sesudah |
|---|---|---|
| Gambar HP di posisi salah, jaringan 1,6 Mbps, prosesor diperlambat 4x | sekitar 1,5 detik | tidak pernah tampil |
| Mode gelap paksa | judul, tanda `+`, dan angka ghost menyatu | sama dengan mode terang |
| Usapan untuk melewati tur | 8 | 5 |
| Usapan untuk seluruh halaman | 26 | 23 |
| Usapan 45° di samping sepeda pada grafik | halaman diam | halaman bergerak 202 px |
| Titik tengah tombol "Sudah minum" dan "Tunda 5 mnt" | tertutup teks lain | bisa ditekan |
| Teks langkah terakhir tur saat bilah alamat menyusut (tiruan, 60 px) | terlihat 21% | 100% |
| Tugas terpanjang saat dibuka, prosesor diperlambat 6x | 556 ms | 379 ms |
| GPU software, gambar per detik | 4, tetap sampai detik ke-20 | 7 sampai 9 mulai detik ke-8 |
| GPU Mac, gambar per detik dan lebar gambar | 60, 780 px | 60, 780 px |

Juga dicek: desktop 1440 px, lebar 320 px, tanpa WebGL, animasi dikurangi, dan cadangan bila browser menolak `fetch` untuk gambar Merapi. Tidak ada error JavaScript di rekaman pembukaan.

`./gradlew` tidak dijalankan karena tidak ada kode Kotlin yang berubah.

## Belum diuji
- Kelancaran di HP dengan angka. Pemilik mencobanya di HP sendiri dan menyatakan aman; GPU software hanya tiruan kasar.
- Mode gelap bawaan Samsung Internet, yang memakai cara sendiri.

## Yang perlu diketahui
- Di HP yang lambat, gambar 3D lebih cepat turun ketajamannya dibanding sebelumnya. Di HP yang kuat tidak berubah.
- Deretan screenshot tetap bergeser ke samping kalau diusap miring 45°. Itu perilaku bawaan browser.

## Mengembalikan versi sebelumnya
`git revert 43ae848e` di `gh-pages`, lalu push.
