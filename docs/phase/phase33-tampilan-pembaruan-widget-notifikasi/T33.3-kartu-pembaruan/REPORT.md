---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: T33.2
Related: D-103, D-289
---

# Laporan — T33.3: Kartu pembaruan dan halaman Setelan

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.3-kartu-pembaruan`
**Status:** Diterima pemilik 2026-12-27

## Ringkasan
Kartu di Beranda memakai gaya B4: versi baru, versi terpasang, dua perubahan dalam satu kalimat, lalu Unduh dan Nanti. Ketuk teksnya untuk membuka Setelan → Pembaruan aplikasi, yang menampilkan semua perubahan dengan tombol Unduh menempel di bawah. Halaman itu juga menampilkan keadaan sudah terbaru, sedang mengecek, gagal, dan belum pernah dicek.

## Perubahan
| Lapisan | File | Keterangan |
|---|---|---|
| Domain | `ReleaseNotes.headline`, `ObserveAvailableUpdateUseCase.installedVersion` | Judul untuk kalimat, versi terpasang |
| Presentation | `UpdateCard.kt` (baru), `HomeScreen.kt`, `HomeViewModel.kt` | Kartu dipindah ke berkas sendiri |
| Presentation | `AppUpdateScreen.kt` | Daftar perubahan dan kartu status |
| UI bersama | `RideCompMark`, `BigButtonStyle.TINT`, `BadgeTone.ACCENT_TINT` | Logo dipakai juga oleh onboarding |
| Alat | `check-release-notes.py`, template | Dua judul pertama paling banyak 24 huruf |

Dependency, izin, dan permintaan jaringan baru: tidak ada.

## Tes
- 4 tes baru dan 1 tes diperluas, terlihat gagal dulu. `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Emulator Android 11, build debug. Lebar 320, 360, dan 410 dp. [Gelap](gambar/gelap.png), [terang dan huruf 1,3 kali](gambar/terang.png).

| Kasus rencana | Hasil |
|---|---|
| 1. Rilis 1, 2, 3, 7, dan 20 poin | Kalimat benar, paling banyak dua baris |
| 2. Kosong dan format lama | Kosong: versi dan tombol saja. Catatan 0.13.0 asli tetap terbaca |
| 3. Link, HTML, teks panjang | Tampil sebagai teks biasa, dipotong |
| 4. "Nanti" | Kartu hilang. Muncul lagi untuk versi lebih baru: sudah dijaga tes lama |

- Unduh membuka halaman GitHub di browser. Mode pesawat menampilkan "Belum bisa mengecek", lalu Coba lagi berhasil.
- Cek ke GitHub sungguhan menyimpan 2.004 huruf isi rilis 0.13.1.
- Log sesi terakhir: tidak ada crash, pelanggaran StrictMode, atau hasil analisis LeakCanary.

## Yang ditemukan dan diperbaiki
- Judul 30 huruf membuat kalimat hanya memuat satu perubahan di layar 360 dp. Karena itu dua judul pertama dibatasi 24 huruf.
- "Download" terpotong di layar 320 dp dengan huruf 1,3 kali. Tombolnya dilebarkan.

## Penyimpangan dari rencana
Layar pendek tidak punya aturan sendiri. Kalimat mengurangi jumlah judul sampai muat dua baris, di semua ukuran layar.

## Keamanan
Isi rilis tetap teks biasa dan terbatas (T33.2). Link yang dibuka hanya halaman rilis dari sumber yang sudah divalidasi (D-103).

## Belum diuji
- Build release, Android 8, dan pembaca layar. Dikerjakan di T33.7.

## Temuan lama, tidak diubah
Label kotak sensor ("Cadence", "Estimated") terpotong di layar 320 dp dengan huruf 1,3 kali.
