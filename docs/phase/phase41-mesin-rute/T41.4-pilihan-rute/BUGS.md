# Bug & temuan — T41.4 Pilihan rute

| # | Temuan | Sumber | Status | Perbaikan |
|---|---|---|---|---|
| 1 | **Pilihan rute terkunci setelah titik ke-21.** Pencarian semua pilihan dibatasi sampai 20 titik. Kalau pengguna memilih "Jalan kecil" lalu menambah titik lagi, tabnya hilang dan rutenya tidak bisa dikembalikan ke Seimbang. | Pengecekan kode, sebelum uji | fixed | Di atas 20 titik, pilihan yang dipakai dan Seimbang tetap tampil. Ada tesnya. |
| 2 | **Rute lama yang petanya sudah dihapus menawarkan garis lurus sebagai "Terpendek".** Tanpa peta, pilihan lain hanya bisa digambar lurus, dan garis lurus selalu paling pendek. | Pengecekan kode, sebelum uji | fixed | Tidak ada pilihan rute kalau potongan yang sama tergambar lurus di satu pilihan dan lewat jalan di pilihan lain. Tesnya gagal di kode sebelum perbaikan. |
| 3 | Data tanjakan yang selesai diunduh tepat saat pilihan dihitung tidak dipakai, jadi "Landai" bisa tidak muncul sampai titiknya diubah. | Pengecekan kode, sebelum uji | fixed | Pilihannya dihitung ulang kalau data tanjakan berubah di tengah hitungan. Tesnya gagal di kode sebelum perbaikan. |
| 4 | Label satu rute tidak muncul di peta kalau tempatnya bertabrakan dengan label lain. Contoh: "Jalan kecil" di Kotabaru, Yogyakarta. | Tangkapan layar emulator | fixed | Tempat semua label dipilih sekaligus, sejauh mungkin satu sama lain. |
| 5 | Garis abu-abu rute lain mirip jalan besar di peta gelap. | Tangkapan layar emulator | fixed | Garisnya lebih terang dan lebih tebal, dengan tepi gelap seperti di mockup. |
| 6 | Di tema terang, garis rute lain hampir hitam dan lebih menonjol daripada rute yang dipilih. | Uji emulator | fixed | Garis rute lain punya warna sendiri di tiap tema: abu-abu terang di tema gelap, abu-abu sedang di tema terang. |
| 7 | Rute lama yang seluruhnya garis lurus menampilkan dua tab dengan garis dan jarak yang sama. | Code review | fixed | Tidak ada pilihan kalau tidak ada satu pun potongan yang lewat jalan. Tesnya gagal di kode sebelum perbaikan. |
| 8 | Mengurungkan dua kali dengan cepat bisa menampilkan baris tab tanpa ada yang terpilih, sampai pencariannya selesai. | Code review | fixed | Baris lama hanya dipertahankan kalau pilihan yang sedang dipakai ada di dalamnya. Tesnya gagal di kode sebelum perbaikan. |
| 9 | Label di peta bisa tertutup judul, pesan "Ketuk peta", atau tombol, terutama di layar 320 dp. | Uji emulator | wontfix | Labelnya menempel di jalan, jadi ikut bergeser bersama peta. Pilihan yang sama selalu ada di tab. |
| 10 | Pilihan yang tidak lagi berbeda tetap tampil setelah pengguna kembali ke Seimbang, sampai titiknya diubah. | Code review | wontfix | Disengaja: baris tab tidak boleh berubah saat diketuk. |
| 11 | Label pilihan bisa tertutup nomor titik kalau bagian yang berbeda dari rute itu pendek dan dekat titiknya. Contoh: "Terpendek" di Kaliurang. | Tangkapan layar emulator, T30.7 | open | Hanya tampilan. Pilihan yang sama selalu ada di tab. |
