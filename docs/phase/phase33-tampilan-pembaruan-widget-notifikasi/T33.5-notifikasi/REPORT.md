---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: T33.1
Related: D-291, D-292, D-293, D-294, T17.2, T33.7
---

# Laporan — T33.5: Notifikasi saat ride

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.5-notifikasi`
**Status:** Diterima pemilik 2026-12-27

## Ringkasan
- Android 8 sampai 15: tiga angka besar, kuning saat dijeda, merah saat insiden.
- Android 16 ke atas: format bawaan sebagai Live Update, dengan jarak di status bar. Saat insiden berubah jadi merah penuh dan berhenti menjadi Live Update (D-292).
- Bar hanya muncul saat mengikuti rute dan menunjukkan progres rute. Bar per jam dihapus.

Gambar: [Android 8](gambar/android8.png), [Android 11](gambar/android11.png), [Android 17](gambar/android17.png).

## Perubahan
| Lapisan | File | Keterangan |
|---|---|---|
| Domain | `RouteTracker.kt` | `RouteProgress.fractionDone`, dipakai widget dan notifikasi |
| Domain | `NotificationProgress.kt` | Dihapus bersama tesnya (bar per jam) |
| Platform | `RideNotice.kt` | Penentu isi notifikasi, tanpa ketergantungan pada Android |
| Platform | `RecordingNotification.kt`, `res/layout/notification_*` | Penggambaran |
| Platform | `AndroidManifest.xml` | Izin `POST_PROMOTED_NOTIFICATIONS` (D-293) |

Jarak ditulis satu desimal, dan bulat mulai 100 km. Dependency baru: tidak ada.

## Tes
- Perbaikan bug menambah 5 tes: `SmsPartsTest` (3), `ReleaseNotesTest` (1), `WidgetUseCasesTest` (1).
- 8 tes baru di `RideNoticeTest`, terlihat gagal dulu. Empat kerusakan yang sengaja dibuat semuanya tertangkap.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL pada kode akhir.

| Emulator | Yang diuji | Hasil |
|---|---|---|
| Android 8 | Merekam, ikut rute, dijeda, dilanjutkan, jeda otomatis, hemat baterai, baterai kritis, insiden, SMS belum terkirim, selesai | Lulus |
| Android 11 | Sama, ditambah SMS terkirim, tema gelap, mil, bahasa Indonesia, lebar 320 dp dengan huruf 1,3 kali | Lulus setelah perbaikan |
| Android 17 | Live Update, chip, dijeda, insiden, kembali merekam, selesai | Lulus setelah izin ditambahkan |

Di Android 17 notifikasi diperbarui sekitar sekali per detik (31 kali dalam 32 detik), tanpa suara. Setelah label "waktu", teks insiden, dan tombolnya diperbaiki, yang diuji ulang hanya Android 11.

## Belum diuji
- Android 12 sampai 16, tampilan merek HP, dan layar kunci.
- Android 8.1 sampai 10 untuk perbaikan SMS dan GPS.
- Keadaan SMS gagal total. Hanya diuji lewat unit test.
- Build release dan pembaca layar (T33.7).

## Keamanan
Izin baru `POST_PROMOTED_NOTIFICATIONS` hanya mengatur tampilan notifikasi dan diberikan otomatis saat pemasangan. PendingIntent tetap immutable. Tidak ada komponen terbuka, data lokasi, atau log baru.

Izin `READ_PHONE_STATE` ditambahkan hanya untuk Android 8.0 (`maxSdkVersion 26`), diminta saat deteksi insiden dinyalakan. App tidak membaca data telepon apa pun (D-294).

Enam bug lama atau temuan review ikut diperbaiki di branch ini. Daftarnya: [BUGS.md](BUGS.md).
