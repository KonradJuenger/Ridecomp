---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.1, T34.4
Related: T34.7, D-301
---

# Laporan — T34.6: Desain Kaca

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.6-kaca`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
Empat desain Kaca selesai: Kaca foto, Kaca rute, Kaca petak, Kaca grafik. Semua 36 desain sekarang bisa digambar.

## Cara kerja
Latar kartu digambar ke gambar 270×480, diburamkan oleh `PixelBlur` (D-301), lalu dipasang di balik panel. Panel yang digeser tetap memperlihatkan bagian latar yang benar. Tanpa foto, latarnya warna tua dengan tiga lingkaran besar seperti mockup. Kalau pengguna memilih warna sendiri, lingkaran ikut warna itu.

## Test
`CardRenderTest` di emulator Android 8: 6 test lulus untuk 36 desain, dua ukuran. Test baru menyembunyikan semua elemen di setiap desain: logo tetap ada dan tidak ada yang crash. Hasil gambar dibandingkan dengan `mockup/kaca.png`.

`./gradlew ktlintCheck detekt test lint`: BUILD SUCCESSFUL.

## Keamanan
Tidak ada izin, komponen, atau dependency baru. Foto hanya diproses di memori.
