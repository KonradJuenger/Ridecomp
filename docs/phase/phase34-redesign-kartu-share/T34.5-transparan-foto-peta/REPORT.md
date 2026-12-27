---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.4
Related: T34.7, T34.8, D-299, D-302
---

# Laporan — T34.5: Desain Transparan, Foto, dan Peta

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.5-transparan-foto-peta`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
24 desain ditambahkan ke mesin gambar: 20 Transparan, 2 Foto, 2 Peta. Belum terlihat di aplikasi sampai T34.7.

## Perubahan
| Bagian | Isi |
|---|---|
| `StickerDesigns` | Empat stiker baru: Rute, Label, Bukit, Grafik. |
| `ReferenceStickers` | 16 stiker lama dari referensi Strava, susunannya sama, font diganti Outfit. |
| `PhotoMapDesigns` | Foto dan Foto dengan grafik; Peta terang dan Peta gelap. |

## Beda dari stiker lama
- Angka besar sekarang punya logo. Sebelumnya tidak ada, dan D-299 mewajibkan logo di semua kartu.
- Statistik di tepi kanan pindah ke kolom kedua kalau tidak muat. Dulu bisa terpotong di ukuran Kotak.
- Stiker lengkap menampilkan elevasi, split, zona detak, dan rekor sekaligus di ukuran Story. Di Kotak hanya elevasi. Pilihan satu per satu hilang, semuanya ikut tombol Grafik di tab Elemen.

## Peta
Sumber peta selalu tampil, tidak bisa digeser, dan punya alas sendiri supaya tetap terbaca kalau panel digeser ke bawahnya. Foto tidak bisa dipasang di kartu peta.

## Test
`CardRenderTest` di emulator Android 8: 5 test lulus untuk 32 desain (semua kecuali Kaca). Setiap desain digambar dalam dua ukuran, dengan rute panjang, foto, dan latar putih. Hasilnya dilihat satu per satu. Peta memakai gambar polos, peta asli diuji di T34.7.

`./gradlew ktlintCheck detekt test lint`: BUILD SUCCESSFUL.

## Keamanan
Tidak ada izin, komponen, atau dependency baru.
