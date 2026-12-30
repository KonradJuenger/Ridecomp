---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: -
Related: T34.6, T34.7, D-301, D-302
---

# Laporan — T34.1: Percobaan buram, blend, galeri, dan sudut

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.1-percobaan`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
Efek kaca dihitung sendiri di gambar kecil, lalu dibesarkan (`PixelBlur` di `:core`). Cara ini sama untuk semua versi Android dan tidak butuh library.

## Hasil di emulator Android 8 (2 core)
| Ukuran | Pertama | Tercepat |
|---|---|---|
| 180×320 | 11,0 ms | 1,2 ms |
| 270×480 | 2,7 ms | 2,6 ms |
| 540×960 | 16,2 ms | 12,2 ms |

Dipakai 270×480. Emulator berjalan di prosesor laptop, jadi HP murah lebih lambat. Perkiraan 10 sampai 20 kali, sekitar 30 sampai 60 ms, tetap di luar thread utama.

## Keputusan
- D-301: satu cara buram untuk semua versi Android.
- D-302: kartu digambar langsung ke gambar, bukan disusun sebagai tampilan lalu difoto. Pratinjau, thumbnail galeri, dan hasil akhir memakai kode yang sama, dan thumbnail bisa dibuat di luar thread utama.

## Belum terbukti di task ini
- Kelancaran galeri diukur di T34.7 dengan layar aslinya.
- Sudut transparan di WhatsApp dan Instagram tidak bisa diuji: kedua aplikasi tidak ada di emulator. Karena itu sudut kartu bawaannya 0.

## Test
`PixelBlurTest`, 3 test: warna rata tidak berubah, tepi tajam menjadi halus ke dua arah, radius ekstrem aman. Gagal dulu sebelum kodenya ada.

## Keamanan
Tidak ada dependency, izin, atau input luar baru.
