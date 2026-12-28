---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.2-latihan
Related: -
---

# Feature Report — T36.4: HP mematikan app dan Upload ke Strava

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.4-bantuan`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Dua halaman bantuan jadi langkah bernomor dengan tombol kembali. Halaman baterai punya tombol yang membuka setelan HP. Halaman Strava menawarkan hubungkan akun dulu, lalu cara manual. Teks usang soal upload otomatis dihapus.

![Halaman bantuan, dua kanan di 320 dp huruf 130%](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:ui-common`) | `StepList` (baru), dua ikon | Langkah bernomor, dipakai dua modul |
| Presentation (`:feature-settings`) | `BatteryHelpScreen`, `PhoneBrand` | Langkah per merek, tombol buka setelan |
| Presentation (`:feature-history`) | `StravaHelpScreen`, `StravaHelpViewModel` (baru) | Kartu hubungkan hanya muncul kalau akun belum terhubung |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource berat. Status Strava dibaca di `viewModelScope`.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar resource.

## 6. Hasil testing
- Test baru: 2 di `StravaHelpViewModelTest`. Lulus.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL. Putaran pertama gagal di lint karena salah tulis di teks Inggris, sudah dibetulkan.
- Emulator Android 17: 360 dp gelap, halaman Strava juga di tema terang, 320 dp gelap dengan huruf 130%. Tombol setelan membuka App info RideComp, bantuan lain dan halaman upload membuka browser, hubungkan Strava membuka halaman Strava.
- Code review: 5 temuan kecil. Dua diperbaiki: tombol setelan tidak membuat app crash kalau HP tidak punya halamannya, dan halaman Strava tidak meloncat saat status dimuat. Tiga ditolak: langkah dan tombol berlabel sama sesuai mockup; daftar langkah dibuat ulang hanya saat halaman digambar ulang dan halamannya statis; teks ringkas per merek tetap dipakai di layar awal, diberi catatan supaya diubah bersama.
- Belum dilihat di layar: langkah untuk Xiaomi, Oppo, Vivo, Infinix, dan Samsung (emulator bermerek Google), akun Strava yang sudah terhubung, HP fisik.

## 7. Keamanan
Tidak ada izin, komponen ter-export, atau input luar baru. Setelan dan browser dibuka lewat intent sistem.

## 8. Penyimpangan dari mockup
- Pada Oppo, Vivo, Infinix, dan Samsung, tombol utama membuka setelan HP, karena langkah pertamanya ada di menu Baterai dan bukan di halaman RideComp.
- Ikon tombol upload ada di kiri teks, sama dengan tombol lain di app.

## 9. Risiko & bug yang diketahui
- B1 (fixed), lihat [BUGS.md](BUGS.md).
- Nama menu tiap merek diambil dari teks lama dan belum dicek di HP aslinya.

## 10. Cara menguji
1. Setelan, HP saya mematikan app, ketuk Buka setelan RideComp.
2. Buka satu ride, ketuk Upload manual di strava.com.
