---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.7, T34.8
Related: D-296, D-299, D-300, D-302
---

# Laporan — T34.9: Uji menyeluruh

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.9-uji-menyeluruh`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
- Build release dengan R8 diuji di emulator Android 8: buka dari Riwayat, galeri, peta, dan bagikan. Tidak ada crash.
- Build debug diuji di emulator Android 17: simpan langsung ke galeri, bagikan, dan lempar kartu.
- APK arm64 16,7 MB, armv7 13,7 MB. Batasnya 20 MB.
- Desain Peta sekarang terbuka di tab Warna, supaya kartunya bisa langsung dilempar. Perubahan ini dibuat setelah build release diuji, jadi baru lewat pemeriksaan otomatis.
- Emulator Android 8 dan image-nya sudah dihapus.

Semua desain: [36-desain.jpg](gambar/36-desain.jpg). Peta di gambar itu memakai latar contoh dari test.

## Kasus dari rencana
| # | Bukti |
|---|---|
| 1 | `ShareCardViewModelTest`; emulator dengan ride trainer dan ride 1,4 km |
| 2 | Emulator dengan ride 204 km |
| 3 | Judul panjang di emulator (km dan mil), `CardRenderTest`. Judul kosong tidak dicoba di layar |
| 4 | `SharePhotoLoaderTest`; foto miring dan foto rusak di emulator Android 8 |
| 5 | `ShareCardViewModelTest`, `ShareCardLineTest`, `ShareStyleTest` (Gayaku tidak bisa membukanya) |
| 6 | `MixedColorTest`, `ShareStyleTest` |
| 7 | `ShareStyleTest`, `CardRenderTest` (logo di 36 desain, dua format) |
| 8 | `ShareStyleTest`, `ShareCardViewModelTest` |
| 9 | Satu kode gambar (D-302); PNG 1080×1080 dari app dicocokkan dengan pratinjau |
| 10 | `ShareStyleRepositoryImplTest` |
| 11 | Emulator: Inggris, Indonesia, dan mil |
| 12 | Animasi HP dimatikan di emulator: kartu langsung berganti |
| 13 | `CardGesturesTest`: pilih dan geser elemen lewat aksi TalkBack, dan cubit dua jari. TalkBack sendiri tidak dinyalakan |

## Pemeriksaan
- `./gradlew ktlintCheck detekt test lint koverVerify`: BUILD SUCCESSFUL.
- Android 8: 11 test layar lulus. Android 17: 9 dari 11. Dua `CardGesturesTest` gagal di sana karena pustaka test (Espresso) belum mendukung Android 17, bukan karena app.
- Kecepatan gulir di emulator tanpa GPU: galeri 57 ms per frame, layar Riwayat 44 ms. Angka ini hanya untuk perbandingan. HP asli belum diukur.
- Memori app di galeri: 195 MB.

## Belum diuji
- Sudut transparan setelah dikirim lewat WhatsApp dan Instagram.
- Kecepatan di HP asli dengan RAM 2 sampai 3 GB.
- MobSF dan scan CVE. Fase ini tidak menambah dependency. Keduanya dijalankan sebelum rilis berikutnya.

## Keamanan
Tidak ada izin, komponen, atau dependency baru di seluruh Fase 34. `<queries>` untuk Instagram dan WhatsApp dihapus.
