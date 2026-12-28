---
Phase: phase36-modernisasi-halaman
Status: in-progress
Depends on: T36.5-detail-rute
Related: -
---

# Feature Report — T36.6: Ringkasan ride dan Rekor

**Tanggal:** 2026-12-28
**Branch:** `feature/T36.6-ringkasan-rekor`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Ringkasan ride dibuka dengan gambar jalur dan jarak besar. Angka lain ada di petak dengan satuan di sampingnya. Tombol Simpan ride dan Buang ride selalu terlihat. Di Rekor, jarak tercepat jadi kartu dua kolom, dan rekor lain jadi baris dengan nama pendek. Rekor dari ride terakhir ditandai "Baru".

![Ringkasan gelap dan terang, Rekor, dan Ringkasan di 320 dp huruf 130%](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:feature-ride`) | `SummaryScreen`, `SummaryViewModel` | Tata letak baru, jalur dari `LoadRoutePreviewUseCase` |
| Presentation (`:feature-training`) | `RecordsUi`, `RecordsViewModel`, `RecordText` | Kartu dua kolom, tanda "Baru", nama pendek |
| Presentation (`:ui-common`) | `ValueWithUnit`, `ListCardRow(titleNote)`, `StatGrid` | Petak jadi dua kolom kalau layar sempit atau huruf besar |

`StatGrid` dipakai juga di Riwayat, Latihan, dan segmen, jadi halaman itu ikut dua kolom di layar sempit.

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada resource baru. Setelah ride disimpan di emulator, service, GPS, dan wakelock lepas (dumpsys). LeakCanary sempat menahan satu objek, lalu objek itu dibersihkan sendiri.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Power estimasi tetap berlabel EST.

## 6. Hasil testing
- Test baru: id ride terakhir di `RecordsViewModel`. Test ringkasan ditambah pemeriksaan jalur.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL, dijalankan sesudah perbaikan review.
- Emulator Android 17: 360 dp gelap dan terang, 320 dp huruf 130%, ringkasan posisi mendatar. Alur yang dicoba dengan GPS simulasi: rekam, jeda, selesai, ubah nama dengan keyboard terbuka, simpan, buang.
- Code review: 6 temuan. Dua diperbaiki: label Power EST kembali kuning, dan tempat gambar jalur disiapkan dari awal supaya isi halaman tidak meloncat. Empat ditolak: arti tanda "Baru" memang ride terakhir (D-308), penanganan galat database sama dengan halaman lain, tahun pada tanggal hanya salah kalau halaman terbuka melewati tahun baru, dan "km" sama di semua bahasa aplikasi.
- Belum dilihat di layar: ringkasan ride tanpa GPS (gambar jalur tidak muncul), ride dengan power meter, HP fisik. HR dan cadence sudah dilihat dengan sensor simulasi.

## 7. Keamanan
Tidak ada izin, komponen ter-export, input luar, atau jaringan baru.

## 8. Penyimpangan dari mockup
- Kalimat petunjuk upload/ekspor tetap ada di bawah nama aktivitas. Mockup menghapusnya, tetapi pemula butuh tahu tempatnya.
- Di posisi mendatar, tombol ikut digulir.

## 9. Risiko & bug yang diketahui
Tanda "Baru" bertahan sampai ride berikutnya disimpan, walau jaraknya berminggu-minggu.

## 10. Cara menguji
1. Rekam ride pendek, jeda, lalu Selesai.
2. Simpan, lalu buka Riwayat, Rekor.
