---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: -
Related: D-96, D-290, T33.6
---

# Laporan — T33.4: Data widget

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.4-data-widget`
**Status:** Diterima pemilik 2026-12-27

## Ringkasan
Satu fungsi di `:core` (`widgetState`) menentukan salah satu dari 12 keadaan widget beserta datanya. Tampilan widget belum berubah; itu T33.6. Yang sudah terasa: widget langsung diperbarui saat ride dijeda, dilanjutkan, atau mulai mengikuti rute, tidak lagi menunggu sampai satu menit.

## Perubahan
| Lapisan | File | Keterangan |
|---|---|---|
| Domain | `WidgetUseCases.kt` | `WidgetState`, `widgetState`, `WidgetLineSource`, data tambahan di `WidgetSummary` |
| Platform | `ThrottledRideWidget` | Tetap sekali semenit, kecuali keadaan berganti |
| App | `RideCompWidget.kt`, `UseCaseModule.kt` | Penyesuaian pemanggil |

Dependency, izin, kueri database, dan skema baru: tidak ada. Bentuk garis memakai `ShareCardLine` dari kartu share.

## Aturan data
- Menit hari ini dihitung dari waktu bergerak semua ride tersimpan hari itu, tanpa melihat intensitasnya.
- Hari latihan dihitung dari rencana latihan yang diikuti (sama seperti widget lama). Kartu latihan di Beranda memakai saran pelatih, jadi angkanya bisa berbeda.
- Garis rute paling banyak 81 titik, sudah diubah ke skala 0..1. Koordinat asli tidak sampai ke widget.
- Kalau database tidak terbaca, ride yang sedang berjalan tetap tampil.

## Tes
- 11 tes baru: 8 di `WidgetUseCasesTest`, 2 di `ThrottledRideWidgetTest`, 1 di `AppModulesTest`.
- Tes throttle terlihat gagal dulu. Tes widget awalnya gagal kompilasi, jadi dibuktikan dengan merusak kodenya di lima tempat. Satu kerusakan awalnya lolos; tesnya diperkuat, lalu kelimanya tertangkap.
- `./gradlew ktlintCheck detekt lint test koverVerify`: BUILD SUCCESSFUL.

| Kasus rencana | Hasil |
|---|---|
| 5. Pindah hari | Keadaan hari baru benar di tes. Pembaruan 30 menit dari sistem tidak berubah |
| 6. Dijeda lalu dilanjutkan | Pergantian langsung digambar (tes). Waktunya dicek di T33.6 |
| 8. Keluar rute | Memakai progres `RouteTracker`, yang berhenti saat keluar rute |

## Keamanan
Data hanya dibaca di HP. Tidak ada komponen, izin, atau log baru.

## Belum diuji
- Di perangkat. Dikerjakan di T33.6 bersama tampilannya.
- Kasus 7 (app dimatikan sistem saat ride) baru bisa diuji setelah widget memakai penghitung waktu di T33.6.
