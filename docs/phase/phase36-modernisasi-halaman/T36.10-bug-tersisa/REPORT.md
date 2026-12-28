---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.7-keselamatan-sensor
Related: phase16-training-coach/T16.5-bottomnav-redesign, phase23-structured-workout/T23.4-hasil-workout, phase30-gdrive-backup/T30.1-4-backup-drive
---

# Feature Report — T36.10: Bug yang tersisa

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.10-bug-tersisa`
**Status:** Menunggu diterima pemilik

## 1. Ringkasan
| Bug | Hasil |
|---|---|
| Kebocoran `TextToSpeech` (T23.4 nomor 7) | Diperbaiki |
| Status GPS tidak terlihat di 320 dp (T16.5) | Diperbaiki |
| Teks berimpitan di layar Sensor (T16.5) | Sudah hilang sejak T36.7 |
| App lain membuka layar restore (T30 nomor 11) | Tidak berlaku |
| Baris terakhir halaman ride tersembunyi (T23.3b nomor 22) | `wontfix`, disetujui pemilik |

**Kebocoran suara.** Setelah ride dengan pengumuman suara, `RecordingService` tertahan di memori. Rantainya: layanan suara Android, `TextToSpeech`, `VoiceAnnouncer`, `RecordingService`. Sekarang `VoiceAnnouncer` hanya menyimpan context aplikasi.

**Status GPS.** Kartu "Lengkapi profilmu" ada di atas dan mendorong status GPS ke luar layar. Selama GPS dicari, kartu itu pindah ke bawah tips. Setelah GPS siap, posisinya kembali di atas seperti dulu. Ini berlaku di semua ukuran layar.

![Sebelum di 320 dp, sesudah di 320 dp, sesudah di 320 dp huruf 130%, sesudah di 360 dp](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Platform | `VoiceAnnouncer` | Menyimpan context aplikasi |
| Presentation (`:feature-ride`) | `PreRideScreen` | Posisi kartu profil saat GPS dicari |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Pemilik dan titik pelepasan TextToSpeech tidak berubah (09 §1).

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks baru.

## 6. Hasil testing
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.
- Tidak ada test otomatis baru. Proyek belum punya alat untuk menguji kebocoran memori atau tata letak ini tanpa perangkat.
- Emulator Android 17, build debug, kebocoran: sebelum perbaikan 1 ride, `RecordingService` tertahan dan heap dump menunjukkan rantai di atas. Sesudah perbaikan 3 ride dengan suara menyala, tidak ada yang tertahan.
- Emulator, status GPS: 320 dp huruf 100% dan 130%, 320×569 dp, dan 360 dp.
- Emulator, layar restore: tujuh cara dari `adb` (tautan `android-app://`, tautan polos, dan ID tujuan navigasi) semuanya berakhir di Beranda. Kode Navigation 2.10.2 juga hanya menerima ID dari app sendiri, dan app tidak mendaftarkan tautan navigasi.
- Belum dilihat di layar: kartu profil di posisi barunya (GPS emulator siap sebelum sempat digulir), tema terang, build release, HP fisik.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru. Kalau versi Navigation diganti atau `navDeepLink` ditambahkan, uji layar restore perlu diulang.

## 8. Penyimpangan
Tidak ada.

## 9. Risiko & bug yang diketahui
Rute memutar karena sambungan jalan pendek hilang (T32.3 nomor 2) dikerjakan di task terpisah.

## 10. Cara menguji
1. Kosongkan profil, buka persiapan ride di dalam ruangan. Status GPS terlihat, kartu profil di bawah tips.
2. Setelan, Ride, layar & baterai, Pengumuman suara 1 km. Rekam lalu simpan ride di build debug. LeakCanary tidak melapor.
