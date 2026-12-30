---
Phase: phase31-route-builder
Status: in-progress
Depends on: T31.5
Related: D-333, D-151
---

# Feature Report — T31.7: Simpan file GPX dari halaman rute

**Tanggal:** 2026-12-30
**Branch:** `feature/T31.7-simpan-gpx-rute` (di atas `feature/T10.22-database-rusak`)
**Status:** Menunggu review pemilik

## 1. Ringkasan
Pengguna minta ekspor .gpx setelah membuat rute. "Bagikan GPX" sudah ada di halaman Simpan rute, tapi hilang begitu rutenya disimpan. Halaman rute sekarang punya tombol **Simpan file GPX** di bawah angka jarak dan tanjakan ([mockup](mockup.png) C, dijadikan satu tombol oleh pemilik, [hasil](hasil.png)). Pengguna memilih foldernya sendiri. Nama filenya ikut nama rute.

Berlaku untuk semua rute: buatan sendiri, hasil import, dan yang dibuat dari ride.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `SaveRouteGpxUseCase` | Menulis GPX lalu menyalinnya ke tempat pilihan pengguna. Penulisnya sama dengan "Bagikan GPX" |
| Domain (`:core`) | `ExportFileNames.ofRoute` | Nama file yang disarankan |
| Presentation (`:feature-routes`) | `RouteDetailScreen`, `RouteDetailViewModel` | Tombol, pemilih folder, dan pesan berhasil atau gagal |
| Design system (`:ui-common`) | `RouteMap(isTouchable)` | Peta kecil di halaman rute tidak menerima sentuhan, supaya halamannya bisa digulir |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
| Resource | Diakuisisi | Dilepas | Diverifikasi dengan |
|---|---|---|---|
| File `RideComp_route.gpx` di folder export app | Tombol diketuk dan folder dipilih | Ditimpa ekspor berikutnya | Kode yang sama dengan T31.5 |
| Aliran ke file tujuan | `copyTo` | `use { }` | Kode yang sama dengan ekspor FIT |

## 5. Checklist kode
- [x] Tanpa magic number, `!!`, atau catch kosong.
- [x] Tulis file di `Dispatchers.IO`.
- [x] Teks dalam dua bahasa.
- [x] Tidak ada perubahan database.

## 6. Hasil testing
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL, 1.612 tes, 0 gagal. APK arm64 16.990.720 byte.
- Unit test baru: 3 (isi file sama dengan rutenya, semua cara gagal, pesan di layar).

Emulator Android 17, build release:

| Yang diuji | Hasil |
|---|---|
| Buat rute, simpan, lalu Simpan file GPX | File ada di folder Download |
| Impor lagi file dari rute buatan sendiri | Nama dan jarak sama |
| Rute dengan ketinggian: bandingkan file asal dan hasil ekspor | 61 titik, selisih 0 |
| Nama rute "Gresik 3/4: Sore & Pulang" | Android menggantinya jadi `Gresik 3_4_ Sore & Pulang.gpx`. Nama di dalam file tetap utuh |
| Simpan tiga kali | `.gpx`, `(1).gpx`, `(2).gpx` |
| Batal di pemilih folder | Kembali ke halaman rute tanpa pesan |
| 360 × 800 dp | Tombol terlihat tanpa menggulir |
| 360 × 640 dp, dan 320 × 640 dp huruf 130% | Tombol tercapai dengan menggulir, teksnya muat |
| Geser peta di layar ride dan di peta layar penuh | Tetap bisa |
| Bahasa Inggris | Benar |

Pesan gagal hanya diuji lewat unit test. Belum diuji di HP fisik.

## 7. Keamanan
- File ditulis di tempat yang dipilih pengguna lewat pemilih file Android. Tidak ada izin baru.
- Nama rute hanya jadi saran nama di pemilih file. Di penyimpanan app namanya tetap `RideComp_route.gpx` (SEC-IN-04).
- Nama rute di dalam XML di-escape, sama seperti "Bagikan GPX".

## 8. Penyimpangan
- Mockup C punya dua tombol. Pemilik meminta satu saja, tanpa kirim.
- "Bagikan GPX" di halaman Simpan rute tidak diubah.

## 9. Risiko & bug yang diketahui
Dua temuan di luar task ini masih terbuka, lihat [BUGS.md](BUGS.md) nomor 3 dan 4.

## 10. Cara menguji
Tab Rute → buka satu rute → Simpan file GPX → pilih folder → Simpan. Buka filenya di Komoot atau aplikasi peta.
