---
Phase: phase33-tampilan-pembaruan-widget-notifikasi
Status: done
Depends on: T33.3, T33.5, T33.6
Related: D-96, D-103, D-290, D-295
---

# Laporan — T33.7: Uji menyeluruh

**Tanggal:** 2026-12-27
**Branch:** `feature/T33.7-uji-menyeluruh`
**Status:** Diterima pemilik 2026-12-27

## Ringkasan
- Build release diuji di emulator Android 8 dan 11: tidak ada crash.
- Satu bug lama ditemukan dan diperbaiki: progres rute bisa melompat saat pengendara menjauh dari rute ([BUGS.md](BUGS.md)).
- Panduan di app punya topik baru "Widget & notifikasi" (Indonesia dan Inggris). README ikut dibetulkan.
- Emulator Android 8 dan 11 beserta image-nya sudah dihapus.

Gambar build release: [Android 11](gambar/android11-release.jpg), [Android 8](gambar/android8-release.jpg).

## Perubahan
| Lapisan | File | Keterangan |
|---|---|---|
| Domain | `RouteTracker.kt` | Progres hanya maju saat pengendara ada di rute |
| Domain, Setelan | `GuideModels.kt`, `GuideUi.kt`, `strings.xml` | Topik panduan `WIDGET` |
| Dokumen | `README.md`, `11-SECURITY-RULES.md` §E | Penjelasan widget yang sudah usang |

## Kasus dari rencana
| # | Bukti |
|---|---|
| 1 sampai 4 | Diuji di [T33.3](../T33.3-kartu-pembaruan/REPORT.md). Kartu dengan 3 poin dilihat lagi di build release Android 11. |
| 5 | Tanggal emulator dimajukan sehari, lalu widget diminta memperbarui: "istirahat" berganti menjadi latihan hari berikutnya. Jadwal 30 menit milik sistem tidak ditunggu. |
| 6 | Jeda dilihat di build release Android 8 dan 11. Lanjut diuji di [T33.6](../T33.6-tampilan-widget/REPORT.md). |
| 7 | App dimatikan berulang di tengah ride sampai sistem menunda menyalakannya 256 detik. Sekitar tiga menit kemudian alarm membangunkan widget, dan waktu yang berjalan sendiri hilang. |
| 8 | Tes baru di `RouteTrackerTest`, terlihat gagal dulu (3.896 m melompat ke 556 m). |
| 9, 10 | Diuji di [T33.6](../T33.6-tampilan-widget/REPORT.md) dan [T33.5](../T33.5-notifikasi/REPORT.md). |
| 11 | `RideNoticeTest`: insiden menang atas jeda. Insiden dan tombolnya diuji di emulator pada T33.5, tetapi belum khusus saat ride dijeda. |

## Tes
- `./gradlew ktlintCheck detekt lint test koverVerify :app:assembleRelease`: BUILD SUCCESSFUL pada kode akhir.
- APK release: 16,5 MB (arm64) dan 13,5 MB (armeabi).
- Uji emulator dilakukan sebelum perbaikan progres rute. Perbaikan itu hanya diuji dengan unit test.

## Pemeriksaan akhir fase
| Pemeriksaan | Hasil |
|---|---|
| Dependency | Tidak berubah dari `main` |
| CVE | Scan ulang gagal: server CISA menolak (403). Berlaku hasil [Fase 30](../../phase30-gdrive-backup/T30.1-4-backup-drive/REPORT.md) di tanggal yang sama: tidak ada High/Critical |
| Lisensi | `generateLicenseReport` berhasil |
| Manifest release | Komponen terbuka: MainActivity, widget, tile (izin sistem), ProfileInstaller (izin DUMP). Izin baru sejak 0.13.1: `POST_PROMOTED_NOTIFICATIONS` (D-293), `READ_PHONE_STATE` khusus Android 8.0 (D-294) |
| Threat model | Baris widget diperbarui |
| MobSF, cek versi dependency baru | **Belum dijalankan.** Wajib sebelum rilis |

## Belum diuji
- Android 9, 10, dan 12 sampai 16, serta tampilan merek HP lain.
- TalkBack. Tidak ada di emulator yang dipakai. Tombol dan angka widget terbaca di pohon aksesibilitas.
- Build release di Android 17.

## Keamanan
Tidak ada input luar, komponen, izin, file, jaringan, atau log baru di task ini.
