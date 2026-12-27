---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.3, T34.7
Related: T34.9, D-296, D-302
---

# Laporan — T34.8: Foto, elemen, teks, dan Gayaku

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.8-kustomisasi`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
- **Foto:** foto sendiri di belakang desain apa pun, kecuali kategori Peta. Bisa digeser, dicubit, diredupkan, dicampur warna kartu, diganti, dan dihapus. Tanpa foto, stiker tetap transparan.
- **Elemen:** sentuh untuk memilih, geser, tarik sudut untuk ukuran dan putaran. Ada garis bantu di tengah, slider ukuran, dan chip untuk menyembunyikan. Logo RideComp tidak punya chip, jadi hanya bisa digeser.
- **Teks:** judul (boleh kosong) dan empat font.
- **Gayaku:** simpan, pakai, dan hapus gaya, paling banyak 20. Foto dan judul tidak ikut disimpan. "Atur ulang" bisa diurungkan.
- Arti geseran mengikuti tab: Foto menggeser foto, Elemen menggeser elemen, tab lain melempar kartu.

## Cara kerja
Satu geseran jari adalah satu langkah di riwayat. Elemen menempel ke tengah dan ke posisi tegak kalau sudah dekat. Posisi jari dicatat terpisah, jadi geseran pelan tidak tertahan.

Foto HP sering disimpan miring dengan catatan arah (EXIF). Catatan itu sekarang dibaca, untuk delapan arah. Foto diperkecil saat dibuka supaya hemat memori.

Untuk TalkBack, kartu di tab Elemen punya aksi pilih elemen berikutnya dan geser ke empat arah.

## Test
- `ShareStyleTest`: menempel ke tengah dan ke posisi tegak.
- `SharePhotoLoaderTest` di emulator Android 8: delapan arah foto, foto 6000×4000, file rusak.
- `CardRenderTest`: 7 test lulus di emulator, 36 desain. Termasuk aturan bahwa logo tidak pernah tertutup atau keluar dari kartu.
- `ShareCardViewModelTest`: 15 test, empat baru untuk temuan review.
- `./gradlew ktlintCheck detekt test lint`: BUILD SUCCESSFUL.
- Dicoba di emulator: foto miring tampil tegak, foto rusak ditolak dengan pesan, geser dan tarik sudut, urungkan, judul dengan keyboard, simpan, pakai, dan hapus gaya, atur ulang.

Cubit dua jari dan aksi TalkBack belum dicoba di layar.

## Code review
Satu reviewer terpisah memeriksa seluruh kode Fase 34. Temuannya diperbaiki di sini, kecuali satu, lihat [BUGS.md](BUGS.md).

## Batasan
Saat keyboard terbuka di layar pendek, kartu tidak terlihat karena tempatnya habis. Judul yang diketik tetap terlihat di kolomnya.

Kalau sistem menutup app saat pemilih foto terbuka, halaman mulai lagi dari galeri.

## Keamanan
Tidak ada izin atau dependency baru. Foto dibaca lewat Photo Picker, hanya disimpan di memori, dan tidak dicatat di log.
