---
Phase: phase35-redesign-segmen
Status: in-progress
Depends on: -
Related: -
---

# Feature Report — T35.1: Daftar segmen

**Tanggal:** 2026-12-28
**Branch:** `feature/T35.1-daftar-segmen`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Tiap segmen punya kartu sendiri: bentuk jalur, panjang, kemiringan, jumlah dilewati, rekor, serta waktu terakhir dan selisihnya. Segmen yang terakhir dilewati ada di atas.

![Daftar segmen](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `SegmentSummary`, `segmentGapMs` | Effort terakhir, selisih, dan rekor baru |
| Data (`:data`) | `SegmentDao.observeSummaries` | Effort terakhir dan urutan baru. Skema tetap v18 |
| Presentation (`:feature-training`) | `SegmentCard`, `SegmentShapeViewModel` | Kartu dan garis jalur |
| Presentation (`:ui-common`) | `relativeDay`, `TrackSketch` | Hari relatif dipakai bersama Riwayat; warna latar garis bisa diatur |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Tidak ada GPS, BLE, wakelock, atau peta. Titik jalur dibaca sekali per kartu yang tampil, paling banyak 100 titik.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Preview kartu untuk tiga keadaan.

## 6. Hasil testing
- Test baru: 6 di `SegmentSummaryTest`, 1 di `RankedEffortsTest` (SQLite di emulator). Lulus.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL.
- Emulator Android 17, build debug, 12 ride dan 4 segmen contoh: 360 dp gelap dan terang, 320 dp gelap. Rapi.
- Belum diuji: font besar, HP fisik, "Rekor baru" di layar (hanya lewat test), temuan LeakCanary dan StrictMode tidak diperiksa khusus.

## 7. Keamanan
Tidak ada izin, komponen ter-export, jaringan, atau input luar baru. Query tanpa parameter dari luar.

## 8. Penyimpangan dari mockup
- Hari ditulis seperti di Riwayat ("Jumat"), bukan "4 hari lalu", supaya seragam.
- Titik mulai dan selesai tidak digambar di kotak kecil.
- "12× dilewati" ada di baris sendiri supaya muat di layar kecil.

## 9. Risiko & bug yang diketahui
Tidak ada yang diketahui.

## 10. Cara menguji
1. Buka Riwayat, lalu Segmen.
2. Bandingkan rekor dan waktu terakhir dengan halaman detail segmen.
