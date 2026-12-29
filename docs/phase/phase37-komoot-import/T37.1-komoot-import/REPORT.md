---
Phase: phase37-komoot-import
Status: in-progress
Depends on: -
Related: -
---

# Feature Report — T37.1 · Impor rute Komoot

**Tanggal** 2026-12-29

**Branch** `feature/T37.1-komoot-import`

## 1. Ringkasan

Buka pemilih tur dari Rute atau Setelan, lewat akun atau tautan. Impor menghasilkan rute lokal yang bisa dipakai tanpa jaringan.

## 2. Perubahan per lapisan

ImportKomootRouteUseCase memeriksa titik dan memakai RouteBuilder. HttpKomootSource dan KomootSessionStore menangani akses jaringan dan sesi. KomootViewModel mengatur daftar tur dan impor. SettingsSection membuka tujuan yang sama. Tidak ada perubahan skema basis data.

## 3. Dependency baru

Tidak ada penambahan library aplikasi.

## 4. Resource dan siklus hidup

Koneksi HTTPS ditutup di finally. Stream dibaca dengan use dan dibatasi 8 MiB. Sesi terenkripsi bertahan sampai pengguna keluar atau sesi dibatalkan.

## 5. Checklist kode

Peninjauan integrasi mempertahankan SHARE_CARD di daftar layar penuh dan aksi Komoot di kedua tata letak Rute untuk layar pendek dan normal. Label tersedia dalam bahasa Inggris dan Indonesia. Logika domain tetap di core, akses jaringan di platform, dan UI mengikuti state ViewModel.

## 6. Hasil pengujian

11 pengujian baru mencakup validasi tautan, batas koordinat dan jumlah titik, kegagalan simpan, halaman tur, sesi kedaluwarsa, keluar akun, dan navigasi Setelan. Lihat hasil pemeriksaan otomatis pada PR. Pengujian perangkat, LeakCanary, StrictMode dan dumpsys masih terbuka.

## 7. Keamanan

- Butir 1, 3, 4 dan 6. Tautan memakai HTTPS dan daftar host Komoot. ID dan koordinat diperiksa. Permintaan API menuju api.komoot.de tanpa mengikuti pengalihan. Surel dan sandi dikirim hanya saat masuk. Token disimpan lewat Keystore di noBackupFilesDir. Tautan dan sandi tidak disimpan bersama rute.
- Butir 2, 5, 7, 9 dan 10. Tidak ada perubahan komponen manifest, PendingIntent, akses SQL, izin atau library aplikasi.
- Butir 8, 11 dan 12. Tidak ada kredensial dalam kode, pesan kesalahan memakai string UI dan tidak ada penambahan menu debug.
- Butir 13. Tidak menyentuh SMS, kontak darurat atau kartu berbagi.

## 8. Pengecualian

Nomor fase dan task bersifat usulan untuk kontribusi ini. Konfirmasi dengan pengelola sebelum penggabungan ke proyek asal.

## 9. Risiko

API tidak resmi bisa berubah. Masuk dengan akun sungguhan dan navigasi di HP belum diuji.

## 10. Cara menguji

Buka Rute lalu Komoot. Impor tautan tur yang dapat diakses dan buka rutenya saat luring. Ulangi lewat Setelan dengan akun, lalu keluar dan pastikan sesi tidak kembali.
