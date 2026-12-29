---
Phase: phase38-worldwide-maps
Status: in-progress
Depends on: -
Related: -
---

# Feature Report — T38.1 · Peta luring dunia

**Tanggal** 2026-12-29

**Branch** `feature/T38.1-worldwide-maps`

## 1. Ringkasan

Cari kota secara lokal, ketik koordinat atau pakai posisi HP. Pilih ukuran area untuk menyimpan jalan dan data ketinggian bila tersedia. Paket provinsi Indonesia tetap tersedia.

## 2. Perubahan per lapisan

WorldArea dan WorldExtract membatasi area dan mengekstrak ubin. PlanetSource memeriksa rentang byte. AndroidWorldMaps dan WorldTerrain menyimpan peta dan ketinggian. WorldMapsViewModel mengatur pencarian, kuota dan pembatalan. Tidak ada perubahan skema basis data.

## 3. Dependency baru

Tidak ada penambahan library aplikasi.

## 4. Resource dan siklus hidup

Pencarian dan unduhan memakai viewModelScope. Unduhan dihentikan ketika keluar. Koneksi ditutup di finally dan file sementara dibersihkan. Posisi memakai FindPositionUseCase yang sudah ada.

## 5. Checklist kode

Peninjauan integrasi memisahkan perubahan format nomor telepon dari peta. Data GeoNames, Protomaps, OpenStreetMap dan sumber elevasi dicantumkan dalam kredit. UI tersedia dalam bahasa Inggris dan Indonesia. Logika domain tetap di core, akses jaringan di platform, dan UI mengikuti state ViewModel.

## 6. Hasil pengujian

11 pengujian baru mencakup ekstraksi Berlin, kedua belahan bumi, byte terpotong, nama file, pencarian kota, tinggi negatif, kuota jaringan dan pembatalan. Lihat hasil pemeriksaan otomatis pada PR. Pengujian perangkat, LeakCanary, StrictMode dan dumpsys masih terbuka.

## 7. Keamanan

- Butir 1, 3, 4 dan 6. Koordinat, kunci snapshot, panjang dan rentang respons diperiksa. Koneksi HTTPS memiliki timeout dan menolak pengalihan. Rentang ubin bisa mengungkap area pilihan. File berada di penyimpanan aplikasi, nama dibatasi dan ruang kosong diperiksa.
- Butir 2, 5, 7, 9 dan 10. Tidak ada perubahan komponen manifest, PendingIntent, akses SQL, izin atau library aplikasi.
- Butir 8, 11 dan 12. Tidak ada kredensial dalam kode, pesan kesalahan memakai string UI dan tidak ada penambahan menu debug.
- Butir 13. Tidak menyentuh SMS, kontak darurat atau kartu berbagi.

## 8. Pengecualian

Nomor fase dan task bersifat usulan untuk kontribusi ini. Konfirmasi dengan pengelola sebelum penggabungan ke proyek asal.

## 9. Risiko

Unduhan nyata, penolakan izin lokasi dan penggunaan di lapangan belum diuji. Data ketinggian bisa tidak tersedia. Ukuran dibatasi dekat kutub dan garis tanggal.

## 10. Cara menguji

Buka Setelan lalu Peta. Cari Berlin, pilih 5 km, unduh melalui Wi-Fi dan buka peta saat luring. Uji pembatalan, lokasi tanpa izin dan penghapusan area.
