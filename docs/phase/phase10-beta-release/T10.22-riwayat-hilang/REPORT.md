---
Phase: phase10-beta-release
Status: in-progress
Depends on: -
Related: D-332
---

# Feature Report — T10.22: Riwayat ride tidak boleh hilang

**Tanggal:** 2026-12-30
**Branch:** `feature/T10.22-database-rusak`
**Status:** Menunggu review pemilik

## 1. Ringkasan
Seorang pengguna melaporkan riwayatnya hilang setelah memperbarui dari 0.10.2, tanpa menghapus aplikasi. Penyebab di HP-nya belum pasti. Dua kemungkinan yang ditemukan sudah ditutup:

1. **Database rusak tidak lagi dihapus.** Sebelumnya Android menghapusnya diam-diam. Sekarang isi yang masih terbaca disalin ke database baru dan file aslinya disimpan. Di Riwayat muncul pemberitahuan dengan tombol "Pulihkan backup" dan "Tutup".
2. **Ride langsung terlihat di HP kecil.** Tantangan bulan ini jadi satu baris yang bisa dibuka, Year in Ride dan Peta semua ride berdampingan ([mockup A](mockup.png), [hasil](hasil-layar-kecil.png)).

Ride yang sudah terhapus di HP pengguna tidak bisa dikembalikan oleh perubahan ini.

## 2. Perubahan per lapisan
| Lapisan | File/kelas | Keterangan |
|---|---|---|
| Domain (`:core`) | `DamageNoticeRepository`, `HasDamageNoticeUseCase`, `DismissDamageNoticeUseCase` | Apakah pengguna masih perlu diberi tahu |
| Data (`:data`) | `DamagedDatabase.kt`, `RestoringOpenHelperFactory` | Menyimpan, menyalin, dan mengganti database yang rusak |
| Data (`:data`) | `DamageNoticeRepositoryImpl`, `PendingRestore` | Penanda berupa file di samping database. Restore backup menghapusnya |
| Presentation (`:feature-history`) | `HistoryScreen`, `HistoryViewModel` | Susunan baru dan pemberitahuan. Halaman kosong bisa digulir sampai tautan restore |
| Design system (`:ui-common`) | `FoldIcon`, `AlertBanner` | Ikon buka/tutup dipakai bersama. Tombol banner muat dua kata di 360 dp |

Cara kerja penyelamatan:
- **Rusak saat database dibuka:** langsung diselamatkan, app lanjut seperti biasa.
- **Rusak saat app dipakai:** database tetap terbuka dan ditandai, jadi rekaman ride lanjut. Penyelamatan jalan saat app dibuka berikutnya.
- **HP penuh atau gagal baca sementara:** tidak ada yang dipindah, dicoba lagi saat app dibuka berikutnya.
- Maksimal 3 file rusak disimpan. Yang pertama tidak pernah ditimpa.

## 3. Dependency baru
Tidak ada.

## 4. Resource & siklus hidup
| Resource | Diakuisisi | Dilepas | Diverifikasi dengan |
|---|---|---|---|
| Dua koneksi SQLite saat penyelamatan | `stageReadable` | Selesai atau gagal (`use { }`) | `DamagedDatabaseTest` |
| File `.rescue` | Mulai penyelamatan | Diganti nama atau dihapus | `a_rescue_that_was_cut_off_is_done_again` |

## 5. Checklist kode
- [x] Tanpa magic number, `!!`, atau catch kosong tanpa alasan.
- [x] Akses file dan database di `Dispatchers.IO`.
- [x] Teks dalam dua bahasa.
- [x] Skema database tidak berubah (v18), jadi tidak ada migrasi.

## 6. Hasil testing
- `./gradlew ktlintCheck detekt lint test koverVerify assembleRelease`: BUILD SUCCESSFUL, 1.609 tes, 0 gagal. APK arm64 16.989.264 byte.
- Tes perangkat `:data`: 49 lulus, 13 di antaranya baru. Tes utamanya gagal di kode lama (40 ride jadi 0).
- Unit test baru: 2 (pemberitahuan ditutup untuk seterusnya, ride baru tidak menghilangkannya).

Emulator Android 17:

| Yang diuji | Hasil |
|---|---|
| Perbarui 0.10.2 ke versi ini (build release), 150 ride | 150 ride tetap ada |
| 360 × 800, 360 × 800 huruf 130%, 360 × 640 dp | Ride terlihat tanpa menggulir di ketiganya |
| Satu halaman database dirusak, lalu Peta semua ride dibuka | App lanjut dipakai, 0 crash |
| Merekam ride di atas database yang rusak | Ride tersimpan, 151 ride setelah penyelamatan |
| Buka app lagi (45 MB, 540.000 titik) | Tampil sekitar 4 detik, pemberitahuan muncul, semua ride ada |
| Tutup, lalu buka lagi | Pemberitahuan tidak muncul lagi |
| Pulihkan backup | Membuka halaman Backup, pemberitahuan hilang |
| Awal file dirusak | App mulai dari kosong dengan "Data ride rusak", file asli disimpan |
| Bahasa Inggris, dan layar 360 × 640 dp huruf 130% | Terbaca penuh |

Kerusakan dibuat di build release sementara yang bisa di-debug. Build itu tidak dibagikan. Penyelamatannya sendiri 0,7–0,8 detik di emulator; HP murah akan lebih lama dan layarnya hitam selama itu. Belum diuji di HP fisik.

## 7. Keamanan
- File yang disimpan berisi data lokasi. Letaknya di penyimpanan internal app dan tidak ikut cloud backup. File itu ikut pindah HP lewat kabel, sama seperti database.
- SQL di luar `@Query` memakai nama tabel dari database app sendiri. Nilai dari pengguna tidak masuk ke SQL.
- Tidak ada izin, komponen, jaringan, atau log baru.

## 8. Penyimpangan
Judul di halaman kosong "Data ride rusak", bukan "Sebagian data ride rusak" seperti di mockup, karena tidak ada ride yang tersisa.

## 9. Risiko & bug yang diketahui
- Kalau awal file yang rusak, isinya tidak bisa disalin otomatis.
- Titik GPS di halaman yang rusak hilang (di uji 45 MB: paling banyak 127 dari 540.000 titik).
- File rusak yang disimpan memakai ruang sebesar database, paling banyak tiga kali.
- Kalau database tidak bisa dibuka dan HP penuh, app tetap crash sampai ada ruang. Datanya tidak dihapus.
- Lihat [BUGS.md](BUGS.md).

## 10. Cara menguji
Buka tab Riwayat di HP kecil. Ride terakhir harus langsung terlihat. Ketuk "Tantangan bulan ini" untuk membuka rinciannya.
