# Bug & temuan — T10.22 Riwayat ride hilang

Laporan pengguna 2026-12-30: riwayat ride hilang setelah memperbarui dari 0.10.2 ke versi terbaru, tanpa menghapus aplikasi. Penyebab di HP pengguna belum dipastikan, menunggu jawabannya.

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | Android menghapus database yang terbaca rusak, dan Room tidak mencegahnya. Satu halaman rusak membuat 40 ride jadi 0 tanpa pesan. Ada di semua versi. | Penelusuran laporan, dibuktikan dengan tes perangkat | fixed | Isi yang masih terbaca disalin ke database baru, file aslinya disimpan. Kalau halaman yang memuat daftar tabel yang rusak, isinya tidak bisa disalin dan hanya filenya yang disimpan. |
| 2 | Di HP kecil (360 × 640 dp, atau 360 × 800 dp dengan huruf 130%) tab Riwayat dibuka tanpa satu ride pun terlihat. Ringkasan bulan, tantangan, Year in Ride, dan Peta semua ride ada di atasnya. Di 0.10.2 daftarnya langsung terlihat. | Uji pembaruan 0.10.2 ke 0.13.1 | open | Menunggu pilihan pemilik ([mockup](mockup.png)). |

Tidak terulang: pembaruan 0.10.2 ke 0.13.1 dengan 1 ride, dengan 150 ride, saat ride sedang direkam, dan setelah aplikasi dimatikan paksa tiga kali. Semua ride tetap ada.
