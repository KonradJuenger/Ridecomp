---
Phase: phase10-beta-release
Status: done
Depends on: T32.3
Related: D-288
---

# Feature Report — T10.21: Persiapan rilis 0.13.1

**Tanggal:** 2026-12-27
**Branch:** `feature/T10.21-persiapan-rilis`
**Status:** Rilis diminta pemilik 2026-12-27

## 1. Ringkasan
Rilis perbaikan berisi T32.2 dan T32.3 (arah jalan satu arah). Versi naik ke 0.13.1 (versionCode 131). Skema database tetap v18. Unduhan APK di README: 1.608 pada 2026-12-27.

## 2. Dependency baru
Tidak ada, jadi scan CVE tidak diulang.

## 3. Pemeriksaan keamanan
| Pemeriksaan | Hasil |
|---|---|
| Secret (gitleaks, 604 commit) | Tidak ada temuan |
| Izin Android | Sama dengan 0.13.0 |
| Sertifikat rilis | Sama (`F4:E9:68:90…:09:41`), kedua APK |

## 4. Hasil testing
- `ktlintCheck detekt lint test koverVerify :app:assembleRelease`: lulus.
- Emulator, 0.13.1 dipasang di atas 0.13.0 dari GitHub: peta Jawa Barat tetap ada, tanpa crash. Rute Unpad ke arah Sumedang 0,69 km di jalan raya.
- Belum diuji: HP fisik dan APK armeabi-v7a.
