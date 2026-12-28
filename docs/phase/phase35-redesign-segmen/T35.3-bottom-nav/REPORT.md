---
Phase: phase35-redesign-segmen
Status: in-progress
Depends on: T35.2-detail-segmen
Related: -
---

# Feature Report — T35.3: Bottom nav

**Tanggal:** 2026-12-28
**Branch:** `feature/T35.3-bottom-nav`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Bar bawah menjadi kartu membulat. Tombol Ride bulat menonjol di tengah, memakai speedometer, dan punya label. Ikon tab berupa garis dan terisi saat halamannya terbuka. Riwayat memakai kalender.

![Bottom nav](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:ui-common`) | `RideCompBottomNav` | Kartu, tab, tombol Ride |
| Presentation (`:ui-common`) | 9 drawable `ic_nav_*` | Ikon garis, ikon terisi, speedometer |
| Presentation (`:ui-common`) | `RideCompDimens` | `screenPaddingBottom` 24 menjadi 32 dp |
| Presentation (`:ui-common`) | `RouteMapDetail` | Kredit peta naik supaya tidak tertutup tombol |
| Presentation (fitur) | Rute, Workout, Halaman data, Sensor | Tombol paling bawah diberi jarak dari tombol Ride |
| App | `TopLevelDestination`, `RideCompApp` | Ikon terisi per tab |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource berat.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Tidak ada animasi, blur, atau bayangan. Ada preview.

## 6. Hasil testing
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL. Tidak ada test unit baru, karena tidak ada logika baru.
- Emulator Android 17: 39 halaman digulir ke bawah di 360 dp. Setelah perbaikan, sembilan halaman diperiksa lagi di 320 dp dengan huruf 130%. Tema terang dilihat di Latihan, Setelan, dan peta aktivitas.
- Tombol Ride diketuk di tiga ketinggian, termasuk bagian yang menonjol: selalu membuka Beranda.
- Huruf 200% di Rute, Workout, dan Sensor: tidak ada yang tertutup.
- Code review: lima temuan. Satu dibetulkan (jarak kartu di perencana rute, yang tidak punya bar bawah). Satu dicatat di [BUGS.md](BUGS.md) (posisi mendatar). Tiga tidak terbukti saat diuji: ketukan di bagian menonjol, huruf besar, dan halaman yang belum diberi jarak. Setelah perbaikan itu yang dijalankan ulang hanya ktlint, detekt, test `:app`, dan build debug.
- Belum diuji: HP fisik dan TalkBack.

## 7. Keamanan
Tidak ada izin, komponen ter-export, data, atau jaringan baru.

## 8. Penyimpangan dari mockup
Tidak ada.

## 9. Risiko & bug yang diketahui
- Posisi mendatar di Rute sempit, lihat [BUGS.md](BUGS.md).
- Koreksi: tombol Ride tidak kembali ke Beranda dari halaman yang dibuka lewat Beranda, misalnya Sensor. Laporan ini semula menyebutnya hanya terjadi lewat pintu debug, dan itu keliru. Bug ini sudah ada sebelum T35.3 dan dibetulkan di T36.1.

## 10. Cara menguji
1. Pindah ke setiap tab, lihat ikon dan kotak aktifnya.
2. Buka satu halaman di dalam Setelan, lalu ketuk Ride.
