---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: T33.4
Related: D-290, D-295, D-127, T33.7
---

# Laporan — T33.6: Tampilan widget

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.6-tampilan-widget`
**Status:** Diterima pemilik 2026-12-27

## Ringkasan
- Dua belas keadaan dalam tiga ukuran: lebar, pipih, dan 2×2.
- Waktu ride berjalan sendiri. Jarak diperbarui tiap menit, dan pergantian keadaan langsung digambar.
- Garis rute bisa dimatikan di Setelan → Ride, layar & baterai. Kalau mati, widget memakai cincin.
- Widget selalu gelap, juga di HP bermode terang (D-295).

Gambar: [lebar](gambar/lebar.png), [pipih](gambar/pipih.png), [2×2](gambar/kecil.png), [ride di Android 11](gambar/android11-ride.png), [ride di Android 17](gambar/android17-ride.png). Pembanding: [mockup](../mockup/widget.png).

## Perubahan
| Lapisan | File | Keterangan |
|---|---|---|
| Domain | `SettingsModels.kt`, `WidgetUseCases.kt` | Pilihan garis rute; total minggu dihapus karena tidak ditampilkan lagi |
| Data | `SettingsMappers.kt` | Kunci `app.widget_line_enabled`, tanpa migrasi database |
| App | `WidgetSize`, `WidgetCards`, `WidgetRenderer`, `WidgetArt` | Ukuran, isi kartu, penggambaran, gambar kecil |
| App | `RideCompWidget.kt` | Tiga ukuran sekaligus di Android 12 ke atas, satu ukuran di bawahnya |
| App | `IncomingWidget.kt`, `RideCompApp.kt` | Tombol "Pilih rencana baru" membuka Latihan |
| Setelan | `RideSettingsScreen.kt` | Sakelar "Garis rute di widget" |

Dependency dan izin baru: tidak ada.

## Tes
- Tes baru: garis rute dimatikan (`WidgetUseCasesTest`), simpan dan baca pilihan (`MappersTest`), pemilihan ukuran (`WidgetSizeTest`). Dua yang pertama terlihat gagal dulu.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL pada kode akhir.

| Emulator | Yang diuji di layar utama | Hasil |
|---|---|---|
| Android 11 | Ikut rute, dijeda, dilanjutkan, jeda otomatis, selesai, tersimpan, istirahat, latihan sebagian, rencana selesai, garis rute dimatikan, ubah ukuran ke 2×2 | Lulus |
| Android 8 | Pasang widget, keadaan tanpa rencana | Lulus |
| Android 17 | Pasang widget, ikut rute, ubah ukuran ke 2×2 | Lulus |

Keadaan lain dilihat lewat halaman uji sementara yang memakai penggambar yang sama (sudah dihapus). Ukuran terkecil dengan huruf 1,3 kali juga dilihat di sana: angka utama tidak terpotong.

## Kasus dari rencana
| # | Hasil |
|---|---|
| 5 | Pindah hari: diperbarui sistem tiap 30 menit. Tidak ditunggu di emulator. |
| 6 | Jeda dan lanjut langsung berganti, waktu tidak meloncat. |
| 7 | App dimatikan paksa: ride pulih dan widget kembali benar dalam hitungan detik, atau sekitar satu menit setelah beberapa kali dimatikan berturut-turut. Kalau HP tidak menyalakan app lagi, alarm menggambar ulang widget. Alarmnya terlihat terjadwal (sekitar 3 sampai 6 menit), tetapi belum terlihat berbunyi sendiri. |
| 9 | Angka utama utuh. Teks widget membesar paling banyak 1,2 kali; keterangan kecil bisa berakhir dengan titik-titik. |
| 10 | Mil dan bahasa Inggris muat. |

## Belum diuji
- Android 9, 10, dan 12 sampai 16, serta layar utama merek HP lain.
- Pembaca layar dan build release (T33.7).

## Batas yang diketahui
- Di Android baru berbahasa Indonesia, waktu yang berjalan ditulis sistem dengan titik (1.12.08), sedangkan waktu yang berhenti memakai titik dua.
- Di bawah Android 12, layar utama yang diputar mendatar memakai gambar ukuran tegak.

## Keamanan
Tidak ada komponen terbuka baru. PendingIntent eksplisit dan immutable. Garis rute adalah bentuk tanpa koordinat, peta, atau nama tempat. Widget terlihat oleh siapa pun yang melihat layar utama, karena itu garisnya bisa dimatikan.
