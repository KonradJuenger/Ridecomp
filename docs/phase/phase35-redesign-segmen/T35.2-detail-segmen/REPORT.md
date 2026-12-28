---
Phase: phase35-redesign-segmen
Status: in-progress
Depends on: T35.1-daftar-segmen
Related: -
---

# Feature Report — T35.2: Detail segmen

**Tanggal:** 2026-12-28
**Branch:** `feature/T35.2-detail-segmen`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Halaman detail segmen dibuka dengan peta, lalu rekor, tiga angka, grafik waktu per ride, dan lima waktu tercepat. "Hapus segmen" pindah ke tombol titik tiga.

![Detail segmen](hasil.png)

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Presentation (`:feature-training`) | `SegmentDetailUi`, `SegmentTrendCard` | Halaman baru dan grafik dengan garis rekor |
| Presentation (`:feature-training`) | `SegmentDetailViewModel`, `SegmentDetailUseCases` | Sumber peta, lintasan terakhir, selisih, rekor baru |
| Presentation (`:ui-common`) | `OverflowMenu`, `ScreenScaffold`, `TopBarBack` | Tombol titik tiga, dipakai lagi di Fase 36 |
| Presentation (`:ui-common`) | `shortDate` | Tahun ditulis hanya kalau beda dari tahun ini |

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
Satu `RouteMap` yang sudah ada, dilepas saat halaman ditutup. Halaman dibuka dan ditutup empat kali di emulator: LeakCanary tidak melaporkan kebocoran.

## 5. Checklist kode
Tanpa magic number, `!!`, atau teks di luar `strings.xml`. Ada preview.

## 6. Hasil testing
- Test baru: 2 di `SegmentViewModelsTest`. Lulus.
- `./gradlew ktlintCheck detekt lint test koverVerify assembleDebug`: BUILD SUCCESSFUL.
- Emulator Android 17: 360 dp gelap dan terang, 320 dp terang dengan huruf 130%, segmen yang belum pernah dilewati.
- Code review: tidak ada bug penting. Empat catatan kecil dibetulkan, dua ditolak dengan alasan (seri bukan rekor baru; tanggal tidak pernah tampil sebelum datanya ada).
- Belum dilihat di layar: garis jalur tanpa peta (hanya preview), "Rekor baru" (hanya test), build rilis, HP fisik.

## 7. Keamanan
Tidak ada izin, komponen ter-export, atau input luar baru. Peta memakai sumber dan pengaturan yang sudah ada.

## 8. Penyimpangan dari mockup
- Tulisan "Rekor 8:30" ada di bawah grafik supaya tidak menabrak garis.

## 9. Risiko & bug yang diketahui
- Lihat [BUGS.md](BUGS.md).
- Di 320 dp dengan huruf 130%, nama segmen panjang memakan sampai lima baris dan label tiga angka terpotong ke baris kedua.

## 10. Cara menguji
1. Riwayat, Segmen, ketuk satu segmen.
2. Ketuk titik tiga, lalu Hapus segmen, lalu Batal.
