---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.8-pemeriksaan-akhir
Related: -
---

# Feature Report — T36.9: Satu gaya dialog

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.9-dialog`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Semua dialog sekarang muncul dari bawah layar dengan gaya yang sama (pilihan A, D-310):
- Konfirmasi: ikon, judul besar, tombol Batal dan aksi berdampingan. Di layar sempit tombolnya bertumpuk.
- Pilih jam: dua roda yang digulir. Warna ungu bawaan Android hilang.
- Pilih tanggal: kalender sendiri. Tanggal lewat tidak bisa dipilih, Simpan mati sampai ada tanggal.
- Isian nama: Simpan mati selama kosong, tombol tetap terlihat di atas keyboard.
- Pilihan: judul besar, yang aktif diberi centang.
- Menu titik tiga: tetap di dekat tombolnya, kini dengan ikon.

Saat menguji ketemu crash lama ketika tujuan latihan pertama kali dipilih. Sudah dibetulkan ([BUGS.md](BUGS.md)).

![Konfirmasi hapus, pilih tanggal, pilih jam, ganti tujuan](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:ui-common`) | `RideCompDialog`, `RideCompBottomSheet`, `ConfirmDialog` | Satu kerangka. Tombol tetap di layar, isinya yang digulir |
| Presentation (`:ui-common`) | `FutureDatePicker`, `TimePickerSheet`, `OverflowMenu`, `ic_edit` | Kalender, roda jam, ikon menu. `PickerDialog` dihapus karena tidak dipakai |
| Presentation (`:feature-*`) | Pemanggil dialog dan lembar | Menyesuaikan parameter dan ikon |
| Data | `DailyPlanDao`, `TrainingGoalDao` dan repository-nya | Perbaikan crash |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource berat baru.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Skema database tidak berubah.

## 6. Hasil testing
- Test baru: `PickerSheetsTest` (susunan kalender, pilihan menit) dan `TrainingPlanStorageTest` di perangkat (gagal di kode lama, lulus di kode baru).
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL pada kode akhir.
- realme RMX3830: konfirmasi hapus, ganti nama dengan keyboard, tanggal, jam, tujuan, metrik, hari rencana, langkah workout, detail peta, dan menu. Diulang di 320 dp huruf 130% tema terang untuk lima di antaranya, dan posisi mendatar untuk jam dan konfirmasi.
- Code review: 6 temuan. Satu dibetulkan: menggeser lembar tepat setelah ketuk Hapus bisa mengirim batal dan hapus sekaligus. Satu diperiksa dan tidak terjadi: semua event menutup dialognya. Sisanya catatan kecil; `LocalDate.now()` di pemilih tanggal sudah begitu sejak dulu.
- Belum dilihat di layar: konfirmasi buang ride saat jeda, putuskan Strava dan Google Drive, unduh peta provinsi, nama gaya kartu, dan sumber elevasi. Semuanya memakai kerangka yang sama.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru.

## 8. Penyimpangan
Tombol konfirmasi memakai teks lengkap ("Hapus rute"), di mockup hanya "Hapus".

## 9. Risiko & bug yang diketahui
Crash B1 masih ada di versi yang sudah dirilis sampai ada rilis baru.

## 10. Cara menguji
1. Rute, buka satu rute, titik tiga, Hapus rute, lalu Batal.
2. Latihan, Persiapan event, pilih tanggal.
3. Latihan, nyalakan Pengingat harian, ketuk jamnya.
