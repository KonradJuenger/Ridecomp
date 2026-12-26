---
Phase: phase27-advanced-maps
Status: in-progress
Depends on: T27.7 (temuan no. 6 dan 11)
Related: D-278
---

# Feature Report — T27.8: Jarak saat GPS melaporkan kecepatan 0, dan peta kosong di Indonesia

**Tanggal:** 2026-12-27
**Branch:** `feature/T27.8-jarak-dan-peta-kosong`
**Status:** Menunggu diterima pemilik

## 1. Ringkasan
- Ride tidak lagi tercatat 0,00 km bila GPS melaporkan kecepatan 0 padahal posisinya bergerak.
- Peta semua ride tanpa ride ber-GPS terbuka di Indonesia, sebelumnya di laut dekat Afrika.

## 2. Perubahan per lapisan
| Lapisan | File | Isi |
|---|---|---|
| `:core` | `ZeroSpeedCheck`, `DistanceTracker`, `RideMetricsAccumulator`, `RideRecorder`, `GpsConfig` | Kecepatan 0 yang salah dibuang (D-278); jalur yang sempat tidak terhitung ditambahkan sekali |
| `:ui-common` | `RouteMapDetail` | Peta tanpa isi menampilkan seluruh Indonesia |

Ride di HP yang GPS-nya melaporkan kecepatan dengan benar dihitung seperti sebelumnya. Ride lama tidak diubah.

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Pengecekan menyimpan posisi 10 detik terakhir saja.

## 5. Hasil testing
- Test gagal dulu: 3 dari 5 test `ZeroSpeedRideTest` (jarak, berhenti lalu jalan lagi, jeda otomatis). Sesudah perbaikan semuanya lulus.
- Test itu juga menjaga: posisi yang bergoyang, melompat, atau meleset saat berhenti tidak menambah jarak, dan gerakan saat jeda tidak ikut dihitung.
- `./gradlew ktlintCheck detekt lint test koverVerify`: lulus, 1.333 test, 0 gagal.
- Emulator, kecepatan GPS 0: 385 m tercatat 0,38 km. Berhenti 30 detik dengan posisi bergoyang 3 m: jeda otomatis menyala, jarak tetap. Ride percobaan dihapus.
- Emulator: peta kosong menampilkan seluruh Indonesia, tegak dan mendatar. Tidak ada test otomatis untuk ini.

## 6. Keamanan
Tidak ada izin, jaringan, komponen, atau log baru. Tidak ada lokasi di log.

## 7. Risiko
- Di HP dengan GPS seperti ini, sekitar 10-15 detik pertama setelah **jeda otomatis** tidak masuk jarak.
- Bergerak di bawah sekitar 5 km/jam dengan kecepatan 0 tetap dianggap diam.
- Belum dicoba di HP asli yang GPS-nya bermasalah.

## 8. Cara menguji (untuk pemilik proyek)
1. Rekam ride seperti biasa; jarak dan jeda otomatis harus sama seperti sebelumnya.
2. Bila semua ride tanpa GPS (misalnya hanya ride indoor), buka Riwayat → peta semua ride: Indonesia terlihat.
