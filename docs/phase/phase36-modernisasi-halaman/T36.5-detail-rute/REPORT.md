---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.4-bantuan
Related: -
---

# Feature Report — T36.5: Detail rute

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.5-detail-rute`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Tombol layar penuh ada di peta. Jarak dan total tanjakan jadi petak. Elevasi memakai grafik yang sama dengan detail ride. Tiap tanjakan jadi baris dengan tombol Jadikan segmen. Tombol Ride rute ini selalu terlihat. Ubah nama, ubah rute, balik arah, dan hapus pindah ke titik tiga.

![Detail rute; paling kanan di 320 dp huruf 130%](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:feature-routes`) | `RouteDetailScreen` | Tata letak baru, dialog ubah nama |
| Presentation (`:feature-routes`) | `RoutesScreen` | Posisi mendatar: tombol ikut digulir bersama daftar |
| Presentation (`:ui-common`) | `isLandscape()`, `ic_expand` | Dipakai bersama tiga halaman |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Peta kecil tetap satu, dilepas `RouteMap` saat halaman ditutup, tidak berubah.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`.

## 6. Hasil testing
- Tidak ada test baru: ViewModel tidak berubah dan test lamanya lulus. Perubahannya hanya tampilan.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL. Setelah perbaikan review, yang diulang hanya ktlint, detekt, test `:feature-routes`, dan build debug (lulus).
- Emulator Android 17: 360 dp gelap dan terang, 320 dp huruf 130%, posisi mendatar. Alur yang dicoba: layar penuh, jadikan segmen, ubah nama, balik arah, hapus.
- Code review: 5 temuan. Satu penting dan diperbaiki: tanpa peta, tombol layar penuh hilang. Sekarang garis rute dan tombolnya tetap ada. Format angka grafik dijadikan konstanta. Tiga ditolak setelah dicek: nama rute panjang di 320 dp tidak menutupi titik tiga, tombol di peta punya latar sendiri, dan nama sudah dirapikan di `RenameRouteUseCase`.
- Belum dilihat di layar: Ubah rute di menu (rute contoh tidak digambar di app), rute tanpa elevasi, kartu "Peta belum tampil", HP fisik. Mode pesawat dicoba: garis rute tampil tanpa ubin dan layar penuh terbuka. Data tanjakan di gambar saya isi sendiri di database emulator.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru.

## 8. Penyimpangan dari mockup
- Grafik elevasi punya angka di sumbunya dan bisa disentuh, karena memakai grafik detail ride.
- Di posisi mendatar, tombol Ride rute ini ada di bawah peta dan ikut digulir. Layarnya terlalu pendek untuk tombol tetap.

## 9. Risiko & bug yang diketahui
- B1 dari T35.3 (Rute posisi mendatar) dibetulkan di sini.
- Nama rute yang sangat panjang memakan banyak baris di judul. Sudah begitu sebelum task ini.

## 10. Cara menguji
1. Rute, buka satu rute, ketuk titik tiga, Ubah nama.
2. Putar HP ke posisi mendatar di halaman Rute.
