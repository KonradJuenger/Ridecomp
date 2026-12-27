---
Phase: phase30-gdrive-backup
Status: in-progress
Depends on: T30.0
Related: BUGS.md
---

# Feature Report — T30.1 sampai T30.4: Backup otomatis ke Google Drive

**Tanggal:** 2026-12-27
**Branch:** `feature/T30-backup-google-drive`
**Status:** Menunggu izin uji pasang ulang dan persetujuan merge

Satu laporan untuk empat task, karena dikerjakan dan diuji sebagai satu alur.

## 1. Ringkasan
Pengguna menghubungkan akun Google sekali dan membuat kata sandi backup. Setelah itu setiap ride baru dikirim ke Drive-nya sendiri dalam keadaan terkunci. Di HP baru, backup dipilih dari daftar lalu dibuka dengan kata sandi. Backup manual ke file tetap ada, dan restore terakhir bisa dibatalkan.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `DriveBackupUseCases`, `DriveUploader`, `DriveConnectUseCases`, `DriveRestoreUseCases`, `BackupUseCases`, `engine/backup/*` | Kapan backup jalan, unggah aman, kunci, retensi, restore, salinan pengaman |
| Data (`:data`) | `RoomBackupDatabase` | Sidik perubahan, pemeriksaan database, salinan yang bisa dihentikan |
| Platform (`:platform`) | `drive/*`, `security/KeystoreCipher`, `backup/AndroidBackupFiles` | Izin Google, HTTPS, penyimpanan status dan kunci |
| Presentation | `DriveBackupScreen`, `BackupScreen`, kartu Beranda, tautan di perkenalan | |

## 3. Dependency baru
`play-services-auth` 22.0.0, disetujui pemilik 2026-12-27 (D-281).

## 4. Resource & siklus hidup
Lihat baris "Unggah backup Google Drive" di `09-RELIABILITY-RULES.md` §1. Diverifikasi dengan unit test dan isi folder kerja di emulator (kosong setelah backup dan restore).

## 5. Checklist kode
Terpenuhi. Pengecualian SEC-BK-02 (kunci disimpan di HP) disetujui pemilik, D-280.

## 6. Hasil testing
- `./gradlew ktlintCheck detekt lint test koverVerify`: lulus. 1.389 unit test, 0 gagal.
- Test di emulator `RoomBackupDatabaseTest`: 3 test, 0 gagal, termasuk database yang sungguh dirusak.
- Build release (R8): berhasil. APK arm64 16,4 MB, sebelumnya 16,1 MB. Alur Drive belum dijalankan di build release.
- Diuji di emulator dengan Drive asli: hubungkan, layar izin Google, kata sandi lemah ditolak, backup otomatis setelah ride, tidak ada file ganda, tanpa Wi-Fi, data seluler sekali pakai, mode pesawat, daftar backup, kata sandi salah, restore, batalkan restore, putuskan, hubungkan lagi, pintu masuk dari perkenalan, bahasa Indonesia.
- Hanya lewat unit test: Drive penuh, HP penuh, ride mulai saat mengunggah, balasan hilang, file rusak di jalan, retensi lebih dari 5 file, ganti kata sandi saat mengunggah, pengingat 7 hari dan cek kata sandi 30 hari.
- **Belum diuji:** backup terlihat setelah app dipasang ulang; file yang diunduh manual dari Drive dibuka dengan "Restore dari file"; layar kecil dan tema terang.

## 7. Keamanan
- Aturan dan threat model diperbarui di `11-SECURITY-RULES.md`. Izin Google hanya `drive.file`.
- Tidak ada izin Android baru dan tidak ada komponen ter-export baru dari RideComp.
- **Belum dijalankan:** scan CVE dan laporan lisensi akhir fase.
- Sisa risiko: Google melihat waktu, ukuran, jumlah ride, nama HP, dan tanda acak HP. Kata sandi yang lupa tidak bisa dipulihkan.

## 8. Penyimpangan dari spesifikasi
Pengingat backup manual (§12.4) diganti kartu Drive saat akun terhubung.

## 9. Risiko & bug yang diketahui
[BUGS.md](BUGS.md). Verifikasi merek di Google belum selesai, jadi tautan kebijakan privasi tidak tampil di layar izin. Google sempat membalas error 500 dua kali, lalu normal.

## 10. Cara menguji (untuk pemilik proyek)
1. Setelan → Backup & export data → Hubungkan Google Drive, buat kata sandi.
2. Simpan satu ride. Kartu berubah menjadi "Semua ride aman".
3. Restore dari Google Drive → pilih backup → masukkan kata sandi.
4. Backup ke file → Batalkan restore terakhir.
