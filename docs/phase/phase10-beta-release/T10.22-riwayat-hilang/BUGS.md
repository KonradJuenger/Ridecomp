# Bug & temuan — T10.22 Riwayat ride hilang

Laporan pengguna 2026-12-30: riwayat ride hilang setelah memperbarui dari 0.10.2 ke versi terbaru, tanpa menghapus aplikasi. Penyebab di HP pengguna belum dipastikan, menunggu jawabannya. Kalau penyebabnya nomor 1, ride-nya hanya bisa kembali dari backup atau Strava.

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Android menghapus database yang terbaca rusak, dan Room tidak mencegahnya. Satu halaman rusak membuat 40 ride jadi 0 tanpa pesan. Ada di semua versi. | Penelusuran laporan, dibuktikan dengan tes perangkat | fixed | Isi yang masih terbaca disalin ke database baru, file aslinya disimpan. Kalau halaman yang memuat daftar tabel yang rusak, isinya tidak bisa disalin dan hanya filenya yang disimpan. |
| 2 | Di HP kecil (360 × 640 dp, atau 360 × 800 dp dengan huruf 130%) tab Riwayat dibuka tanpa satu ride pun terlihat. Ringkasan bulan, tantangan, Year in Ride, dan Peta semua ride ada di atasnya. Di 0.10.2 daftarnya langsung terlihat. | Uji pembaruan 0.10.2 ke 0.13.1 | fixed | Mockup A: tantangan dilipat, dua tombol berdampingan. |
| 3 | Kalau kerusakan ketemu saat app dipakai, app crash begitu database dipakai lagi, karena Room memegang koneksi yang sudah ditutup. Ada di semua versi. | Uji emulator | fixed | Database tetap terbuka, penyelamatan menunggu app dibuka berikutnya. |
| 4 | Penyelamatan 45 MB butuh sampai 19 detik dengan layar hitam. | Uji emulator | fixed | Disalin oleh SQLite sendiri, jadi 0,7–0,8 detik. |
| 5 | Halaman Riwayat yang kosong: di 360 × 640 dp dengan huruf 130%, tautan "Punya backup? Restore dari file" tertutup tombol Ride. | Uji emulator | fixed | Diberi jarak bawah, bisa digulir. |

Tidak terulang: pembaruan 0.10.2 ke 0.13.1 dengan 1 ride, dengan 150 ride, saat ride sedang direkam, dan setelah aplikasi dimatikan paksa tiga kali. Semua ride tetap ada.
