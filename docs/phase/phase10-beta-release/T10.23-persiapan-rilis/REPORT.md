---
Phase: phase10-beta-release
Status: done
Depends on: T10.22, T31.7, T41.5
Related: D-332, D-333, SUP-06
---

# Feature Report — T10.23: Persiapan rilis 0.14.0

**Tanggal:** 2026-12-30
**Branch:** `feature/T10.23-persiapan-rilis`
**Status:** Rilis diminta pemilik 2026-12-30

## 1. Ringkasan
Rilis berisi Fase 33 sampai 36, Fase 41, T27.9, T32.5 sampai T32.7, T10.22, dan T31.7. Versi naik ke 0.14.0 (versionCode 140). Skema database tetap v18. Isinya di [catatan rilis](../../../releases/RELEASE-NOTES-0.14.0.md).

Unduhan APK di README: 1.937 pada 2026-12-30, ditulis "lebih dari 1.900".

## 2. Dependency baru
Tidak ada. File Gradle tidak berubah sejak 0.13.1, selain nomor versi. Font Outfit (OFL) ikut di APK, lisensinya ada di halaman Lisensi (D-298).

## 3. Pemeriksaan keamanan
| Pemeriksaan | Hasil |
|---|---|
| CVE (OSV, 646 dependency) | High/Critical 0. Sisa 8 Low/Moderate, hanya di alat build. [Hasil](../../../reports/security/release-0.14.0-osv-scan.txt) |
| OWASP Dependency-Check | Tidak dijalankan. Unduhan data CISA ditolak (403). OSV dipakai sebagai alternatif (SUP-06) |
| Secret (gitleaks, 723 commit) | Tidak ada temuan |
| Versi dependency (SUP-10) | Ada versi baru untuk Kotlin, Compose, Lifecycle, OkHttp, dan ktlint. Tidak dinaikkan di rilis ini supaya yang dirilis sama dengan yang diuji |
| Izin Android | Dua izin baru dibanding 0.13.1: `POST_PROMOTED_NOTIFICATIONS` (D-293) dan `READ_PHONE_STATE` khusus Android 8.0 (D-294). Yang kedua ditambahkan ke PRIVACY |
| Sertifikat rilis | Sama (`F4:E9:68:90…:09:41`), kedua APK |
| `mobsfscan` 0.4.5 atas kode sumber | Tidak ada masalah nyata, rinciannya di bawah. APK tidak dipindai langsung |

Temuan `mobsfscan` berlabel ERROR:
- `View.GONE` di widget dan notifikasi (8 tempat): hanya menyembunyikan bagian yang kosong, tidak ada data rahasia di sana.
- Pembajakan task (2): berlaku untuk `targetSdk` di bawah 29. Aplikasi ini 37 dan sudah memakai `taskAffinity=""`.

WARNING sama jenisnya dengan rilis 0.12.0 ([T10.19](../T10.19-persiapan-rilis/REPORT.md)): kata "password" dan "key" yang bukan rahasia, query SQL tanpa input pengguna, dan `allowBackup` yang dibatasi aturan backup.

## 4. Hasil testing
- `ktlintCheck detekt lint test koverVerify assembleRelease generateLicenseReport`: lulus.

Emulator Android 17, APK rilis arm64 0.14.0:

| Yang diuji | Hasil |
|---|---|
| 0.10.2 berisi 150 ride, langsung dipasang 0.14.0 | 150 ride utuh |
| 0.10.2, lalu 0.13.1, lalu 0.14.0 | 150 ride utuh |
| 0.14.0 dipasang saat ada ride 0.13.1 yang belum disimpan | Ditawarkan lagi di Beranda, dilanjutkan, tersimpan sebagai ride ke-151 |
| Ride baru di 0.14.0, aplikasi ditutup paksa di tengah jalan | 0,31 km selamat, tersimpan sebagai ride ke-152 |
| Notifikasi ride, detail ride, galeri kartu share | Tampil |
| Impor GPX, lalu Simpan file GPX | Berhasil |
| Crash dan ANR | 0 |

Belum diuji: HP fisik, APK armeabi-v7a, dan kartu pembaruan yang membaca catatan rilis ini, karena baru terpakai di versi sesudah 0.14.0.

## 5. Risiko & bug yang diketahui
Penyebab pasti riwayat hilang di HP pelapor belum diketahui (T10.22). Temuan yang masih terbuka: [T31.7](../../phase31-route-builder/T31.7-simpan-gpx-rute/BUGS.md) nomor 3 dan 4, [T41.2](../../phase41-mesin-rute/T41.2-tanjakan/BUGS.md) nomor 6, [T41.5](../../phase41-mesin-rute/T41.5-uji-menyeluruh/BUGS.md) nomor 7, dan [T41.8](../../phase41-mesin-rute/T41.8-panel-geser/BUGS.md) nomor 10.
