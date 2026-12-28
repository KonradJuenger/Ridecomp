---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: -
Related: ../../phase35-redesign-segmen/T35.3-bottom-nav
---

# Feature Report — T36.1: Beranda

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.1-beranda`
**Status:** Menunggu review pemilik

## 1. Ringkasan
MULAI RIDE sekarang terlihat tanpa menggulir. Hanya satu pemberitahuan tampil per waktu. Tujuan latihan jadi satu baris. Ride terakhir punya gambar jalur dan bisa diketuk.

![Beranda](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:feature-ride`) | `HomeScreen`, `TrainingTodayCard` | Kartu sensor dan tombol, pemberitahuan, ride terakhir |
| Presentation (`:feature-ride`) | `HomeViewModel`, `HomeNotice` | Urutan pemberitahuan, jalur ride terakhir |
| Presentation (`:ui-common`) | `ic_target`, `rideSketchSize` | Ikon dan ukuran baru |
| App | `navigateToTopLevel` | Perbaikan tombol Ride, lihat bagian 9 |

Urutan pemberitahuan: ride yang belum tersimpan, backup, versi baru, peta offline, lalu tips (D-307).

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource berat. Jalur ride terakhir dibaca sebagai contoh titik yang jumlahnya dibatasi, sama seperti di Riwayat.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Waktu dari `Clock`.

## 6. Hasil testing
- Test baru: 2 di `HomeViewModelTest` (urutan pemberitahuan, jalur ride terakhir). Lulus.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL.
- Emulator Android 17: 360 dp gelap dan terang, 320 dp gelap dengan huruf 130%.
- Tombol Ride diuji dari Sensor, detail ride, dan Profil: selalu kembali ke Beranda.
- Code review: lima temuan. Satu dibetulkan (riwayat dipantau dua kali). Empat ditolak setelah diperiksa: tanggal awal sudah diisi di `init`; status tab yang tersimpan memang perilaku yang diinginkan; daftar hanya berisi ride yang selesai; kegagalan database juga menghentikan query lain. Setelah perbaikan itu yang dijalankan ulang: ktlint, detekt, test `:feature-ride` dan `:app`, build debug, dan Beranda di emulator.
- Belum dilihat di layar: ride yang belum tersimpan, kartu versi baru, tips, ride sedang berjalan, ride tanpa GPS, HP fisik.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru.

## 8. Penyimpangan dari mockup
- Tulisan "di-backup" memakai tanda hubung, sama dengan bagian lain aplikasi.
- Kartu versi baru tetap memakai desain T33.3.

## 9. Risiko & bug yang diketahui
- Dibetulkan: tombol Ride tidak berfungsi di halaman yang dibuka dari Beranda ([B2](../../phase35-redesign-segmen/T35.3-bottom-nav/BUGS.md)). Tidak ada test otomatis untuk ini, karena butuh dependency test navigasi.

## 10. Cara menguji
1. Buka Beranda, tutup satu pemberitahuan, lihat yang berikutnya.
2. Ketuk HR, lalu ketuk Ride.
3. Ketuk ride terakhir.
