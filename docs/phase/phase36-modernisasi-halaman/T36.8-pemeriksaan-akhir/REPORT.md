---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.7-keselamatan-sensor
Related: -
---

# Feature Report — T36.8: Pemeriksaan akhir

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.8-pemeriksaan-akhir`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Halaman yang belum dinilai audit sudah saya buka satu per satu. Kebanyakan sudah seragam. Yang dibetulkan:
- Halaman data: kotak metrik dulu tidak kelihatan batasnya. Sekarang jadi kartu seperti di layar ride.
- Tampilan: judul bagian sejajar dengan kartunya.
- Tombol SIMPAN di Profil, UNDUH di Pembaruan, dan MULAI RIDE PERTAMA di Riwayat memakai huruf biasa (D-309).
- Ringkasan ride: "Avg HR" jadi "HR rata-rata".
- Layar kecil dengan huruf besar: kata patah di Setelan, Riwayat, Beranda, dan Workout baru.
- Peta dan file backup tidak lagi membaca disk di thread utama (B1 dari T35.2).

![Halaman data; Setelan sebelum dan sesudah, Beranda sesudah, di 320 dp huruf 130%](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:ui-common`) | `isNarrow()`, `ListCardRow`, `StatGrid`, `MapEngine` | Nilai baris pindah ke bawah judul di layar sempit |
| Presentation (`:feature-ride`) | `DataPagesEditorScreen`, `NoticeCard` di Beranda | Kotak terlihat, tautan pindah ke bawah teks di layar sempit |
| Presentation (`:feature-history`, `:feature-settings`, `:feature-training`) | `MonthCard`, `DisplayUi`, header editor workout | Lihat ringkasan |
| Platform | `AndroidBackupFiles` | Folder ekspor dibaca saat dipakai |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`.

## 6. Hasil testing
- Tidak ada test baru: tidak ada logika baru. Test lama lulus.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL pada kode akhir.
- Emulator Android 17: 20 halaman di tema terang, 320 dp, huruf 130%. Halaman yang diubah dilihat lagi di 360 dp gelap. Tidak ada crash.
- StrictMode: membuka Beranda lalu detail rute dari keadaan mati dulu memunculkan dua pelanggaran baca disk, sekarang nol.
- Code review: 5 temuan, tanpa perubahan kode. Yang ditandai penting keliru: `DataGrid` sudah memotong dan mewarnai tiap kotak. Empat lainnya catatan kecil tentang gaya atau kasus yang memang disengaja (susunan bertumpuk juga berlaku di HP biasa kalau hurufnya sangat besar).
- HP fisik realme RMX3830 (Android 15, 720x1600), build debug, data contoh: 20 halaman, Bandingkan ride, tema terang, huruf 130%, posisi mendatar, keyboard di isian kontak. Tidak ada crash.
- Ride 1:43 di HP itu dengan GPS dan sensor HR simulasi: sensor putus tidak menghentikan rekaman, ride tersimpan, service berhenti setelahnya.
- LeakCanary di HP itu menemukan satu kebocoran 0,8 MB setelah layar diputar. Penahannya `UniGestureDetector` milik ROM realme/Unisoc, bukan kode RideComp.
- Belum dicoba: GPS dan sensor Bluetooth asli, SMS uji, Hasil workout, topik bantuan satu per satu, kelancaran di build release.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru.

## 8. Penyimpangan
Tidak ada mockup untuk task ini.

## 9. Risiko & bug yang diketahui
Profil aktivitas, Ubah profil, dan Ride, layar & baterai belum disentuh. Itu T36.3, menunggu gaya dialog (T36.9).

## 10. Cara menguji
1. Setelan, Halaman data, ketuk satu kotak.
2. Besarkan huruf HP, buka Setelan.
