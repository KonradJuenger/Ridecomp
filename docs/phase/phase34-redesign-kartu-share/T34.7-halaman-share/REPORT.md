---
Phase: phase34-redesign-kartu-share
Status: done
Depends on: T34.3, T34.4, T34.5, T34.6
Related: T34.8, D-299, D-300, D-302
---

# Laporan — T34.7: Galeri, halaman atur, dan tumpukan kartu

**Tanggal:** 2026-12-28
**Branch:** `feature/T34.7-halaman-share`
**Status:** Diterima (keputusan didelegasikan pemilik 2026-12-28)

## Ringkasan
- **Galeri** "Pilih gayamu": semua desain dengan data ride asli, saringan kategori, dua kolom. Stiker transparan dipotong setinggi isinya dan tampil di atas kotak-kotak gelap.
- **Halaman atur:** kartu depan bisa dilempar ke kiri atau kanan, dua kartu berikutnya mengintip di belakang. Warna halaman mengikuti kartu.
- **Tab:** Warna, Kaca, Sudut, Data, Ukuran. Urungkan dan Ulangi sudah jalan. Foto, Elemen, Teks, dan Gayaku menyusul di T34.8.
- **Simpan:** Android 10 ke atas langsung ke galeri (`Pictures/RideComp`), Android 8 dan 9 lewat pemilih lokasi. Tanpa izin baru.
- Lima desain lama, tombol langsung Instagram dan WhatsApp, serta `<queries>` di manifest dihapus.

## Cara kerja
Pratinjau, gambar kecil, dan hasil memakai fungsi gambar yang sama (D-302). Gambar kecil dibuat paling banyak dua sekaligus di luar thread utama. Buram kaca dihitung ulang di luar thread utama; saat slider digeser hanya nilai terbaru yang dihitung. Animasi memakai Compose, yang langsung selesai kalau animasi HP dimatikan.

Warna buatan sendiri memakai dua slider (warna, gelap ke terang). Hitungannya di `MixedColor` dan punya test.

## Beda dari mockup
- Pilihan warna satu baris (Siap pakai, Latar, Garis), bukan dua baris, supaya kartu tidak mengecil di layar pendek.
- Sudut kartu di pratinjau sama persis dengan hasilnya. Kalau "Sudut kartu" 0, pratinjaunya juga siku.
- Dua desain bernama kembar di rencana diberi nama beda: "Stiker grafik" dan "Rute & jarak".

## Test
- `ShareCardViewModelTest` (11 test): desain sesuai data, privasi, saringan, tumpukan, riwayat per desain, satu geseran satu langkah, foto, Gayaku, kunci saat menggambar.
- `MixedColorTest`, `ShareCardLineTest`.
- `./gradlew ktlintCheck detekt test lint`: BUILD SUCCESSFUL.
- Emulator Android 8 dengan ride contoh 42,6 km: galeri, saringan, lempar kartu, slider, urungkan, format kotak, peta asli, bagikan, dan simpan lewat pemilih lokasi. File PNG tersimpan 1,29 MB.

Belum diuji di task ini: simpan ke galeri Android 10+, TalkBack, dan build release. Masuk T34.9.

## Keamanan
Tidak ada izin, komponen, atau dependency baru. Dua entri `<queries>` hilang, jadi app tidak lagi memeriksa aplikasi lain. File tetap dibagikan lewat FileProvider.
