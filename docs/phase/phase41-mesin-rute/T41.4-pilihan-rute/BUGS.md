# Bug & temuan — T41.4 Pilihan rute

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | **Pilihan rute terkunci setelah titik ke-21.** Pencarian semua pilihan dibatasi sampai 20 titik. Kalau pengguna memilih "Jalan kecil" lalu menambah titik lagi, tabnya hilang dan rutenya tidak bisa dikembalikan ke Seimbang. | Pengecekan kode, sebelum uji | fixed | Di atas 20 titik, pilihan yang dipakai dan Seimbang tetap tampil. Ada tesnya. |
| 2 | **Rute lama yang petanya sudah dihapus menawarkan garis lurus sebagai "Terpendek".** Tanpa peta, pilihan lain hanya bisa digambar lurus, dan garis lurus selalu paling pendek. | Pengecekan kode, sebelum uji | fixed | Tidak ada pilihan rute kalau potongan yang sama tergambar lurus di satu pilihan dan lewat jalan di pilihan lain. Tesnya gagal di kode sebelum perbaikan. |
| 3 | Data tanjakan yang selesai diunduh tepat saat pilihan dihitung tidak dipakai, jadi "Landai" bisa tidak muncul sampai titiknya diubah. | Pengecekan kode, sebelum uji | fixed | Pilihannya dihitung ulang kalau data tanjakan berubah di tengah hitungan. Tesnya gagal di kode sebelum perbaikan. |
| 4 | Label satu rute tidak muncul di peta kalau tempatnya bertabrakan dengan label lain. Contoh: "Jalan kecil" di Kotabaru, Yogyakarta. | Tangkapan layar emulator | fixed | Tempat semua label dipilih sekaligus, sejauh mungkin satu sama lain. |
| 5 | Garis abu-abu rute lain mirip jalan besar di peta gelap. | Tangkapan layar emulator | fixed | Garisnya lebih terang dan lebih tebal, dengan tepi gelap seperti di mockup. |
